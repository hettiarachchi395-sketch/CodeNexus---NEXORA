// Run from the frontend folder:  node --test src/lib/circuit.test.js
import test from "node:test";
import assert from "node:assert/strict";
import { analyseCircuit, litLeds } from "./circuitRules.js";
import { BOARD, EXAMPLE_CIRCUIT, PARTS } from "./circuitParts.js";
import * as edits from "./circuitEdits.js";

// Short way to write a circuit: build(["led1", "arduino1"], ["led1.anode-arduino1.5v"])
const build = (ids, wires) => ({
  parts: ids.map((id) => ({ id, type: id.replace(/\d+$/, ""), x: 0, y: 0 })),
  wires: wires.map((text, i) => {
    const [from, to] = text.split("-");
    return { id: `wire${i + 1}`, from, to };
  }),
});

const BASIC = ["arduino1", "resistor1", "led1"];
const GOOD = ["arduino1.13-resistor1.a", "resistor1.b-led1.anode", "led1.cathode-arduino1.gnd"];

test("the example circuit passes every check", () => {
  const result = analyseCircuit(EXAMPLE_CIRCUIT);
  assert.equal(result.ok, true);
  assert.equal(result.warning, null);
  assert.deepEqual(result.checks, { power: true, ledPower: true, resistor: true, noShort: true });
});

test("the resistor may be on the ground side", () => {
  const circuit = build(BASIC, ["arduino1.5v-led1.anode", "led1.cathode-resistor1.a", "resistor1.b-arduino1.gnd"]);
  assert.equal(analyseCircuit(circuit).ok, true);
});

test("open circuit: no wire from the LED - leg to ground", () => {
  const result = analyseCircuit(build(BASIC, GOOD.slice(0, 2)));
  assert.equal(result.problem, "Open circuit: the LED - leg has no wire to ground (GND).");
  assert.deepEqual(result.checks, { power: true, ledPower: false, resistor: false, noShort: true });
});

test("open circuit: no wire from power to the LED + leg", () => {
  const result = analyseCircuit(build(BASIC, ["led1.cathode-arduino1.gnd"]));
  assert.match(result.problem, /^Open circuit: the LED \+ leg/);
});

test("open circuit: battery + with Arduino ground is not one loop", () => {
  const circuit = build(
    ["arduino1", "battery1", "resistor1", "led1"],
    ["battery1.plus-resistor1.a", "resistor1.b-led1.anode", "led1.cathode-arduino1.gnd"],
  );
  assert.match(analyseCircuit(circuit).problem, /same power source/);
});

test("short circuit: power wired straight to ground", () => {
  const result = analyseCircuit(build(BASIC, [...GOOD, "arduino1.5v-arduino1.gnd"]));
  assert.match(result.problem, /^Short circuit/);
  assert.equal(result.checks.noShort, false);
});

test("short circuit: two power pins joined", () => {
  const result = analyseCircuit(build(BASIC, [...GOOD, "arduino1.5v-arduino1.13"]));
  assert.match(result.problem, /two power pins/);
});

test("short circuit: a wire across the LED", () => {
  const result = analyseCircuit(build(BASIC, [...GOOD, "led1.anode-led1.cathode"]));
  assert.match(result.problem, /both legs/);
  assert.equal(result.checks.noShort, false);
});

test("short circuit: a button across the power", () => {
  const circuit = build(
    [...BASIC, "button1"],
    [...GOOD, "arduino1.5v-button1.a", "button1.b-arduino1.gnd"],
  );
  assert.match(analyseCircuit(circuit).problem, /^Short circuit/);
});

test("missing resistor", () => {
  const circuit = build(["arduino1", "led1"], ["arduino1.13-led1.anode", "led1.cathode-arduino1.gnd"]);
  const result = analyseCircuit(circuit);
  assert.match(result.problem, /^Missing resistor/);
  assert.deepEqual(result.checks, { power: true, ledPower: true, resistor: false, noShort: true });
  assert.deepEqual(litLeds(circuit), []);
});

test("missing resistor: a wire that skips the resistor", () => {
  const result = analyseCircuit(build(BASIC, [...GOOD, "resistor1.a-resistor1.b"]));
  assert.match(result.problem, /^Missing resistor/);
});

test("backwards LED", () => {
  const circuit = build(BASIC, ["arduino1.13-resistor1.a", "resistor1.b-led1.cathode", "led1.anode-arduino1.gnd"]);
  assert.match(analyseCircuit(circuit).problem, /^Backwards LED/);
  assert.deepEqual(litLeds(circuit), []);
});

test("no power and no LED are reported", () => {
  assert.match(analyseCircuit(edits.EMPTY_CIRCUIT).problem, /^No power/);
  assert.match(analyseCircuit(build(["arduino1"], [])).problem, /^No LED/);
});

test("9 V with one resistor passes with a warning, two resistors do not warn", () => {
  const one = build(
    ["battery1", "resistor1", "led1"],
    ["battery1.plus-resistor1.a", "resistor1.b-led1.anode", "led1.cathode-battery1.minus"],
  );
  assert.equal(analyseCircuit(one).ok, true);
  assert.match(analyseCircuit(one).warning, /About 32 mA/);

  const two = build(
    ["battery1", "resistor1", "resistor2", "led1"],
    ["battery1.plus-resistor1.a", "resistor1.b-resistor2.a", "resistor2.b-led1.anode", "led1.cathode-battery1.minus"],
  );
  assert.equal(analyseCircuit(two).warning, null);
});

test("three LEDs in one line are too many for 5 V", () => {
  const circuit = build(
    ["arduino1", "resistor1", "led1", "led2", "led3"],
    ["arduino1.5v-resistor1.a", "resistor1.b-led1.anode", "led1.cathode-led2.anode", "led2.cathode-led3.anode", "led3.cathode-arduino1.gnd"],
  );
  assert.match(analyseCircuit(circuit).problem, /^Not enough voltage/);
});

test("with two LEDs the message says which one is wrong", () => {
  const circuit = build([...BASIC, "led2"], GOOD);
  assert.match(analyseCircuit(circuit).problem, /LED 2/);
});

test("pin 13 follows the program, 5V stays on", () => {
  assert.deepEqual(litLeds(EXAMPLE_CIRCUIT, { pin13High: true }), ["led1"]);
  assert.deepEqual(litLeds(EXAMPLE_CIRCUIT, { pin13High: false }), []);
  const onFiveVolts = build(BASIC, ["arduino1.5v-resistor1.a", ...GOOD.slice(1)]);
  assert.deepEqual(litLeds(onFiveVolts, { pin13High: false }), ["led1"]);
});

test("a push button lights the LED only while held", () => {
  const circuit = build(
    [...BASIC, "button1"],
    ["arduino1.5v-button1.a", "button1.b-resistor1.a", "resistor1.b-led1.anode", "led1.cathode-arduino1.gnd"],
  );
  assert.equal(analyseCircuit(circuit).ok, true);
  assert.deepEqual(litLeds(circuit), []);
  assert.deepEqual(litLeds(circuit, { pressed: ["button1"] }), ["led1"]);
});

test("only one Arduino and one battery, many LEDs", () => {
  let circuit = edits.addPart(edits.EMPTY_CIRCUIT, "arduino");
  assert.equal(edits.addPart(circuit, "arduino"), circuit);
  circuit = edits.addPart(edits.addPart(circuit, "led"), "led");
  assert.deepEqual(circuit.parts.map((p) => p.id), ["arduino1", "led1", "led2"]);
});

test("new parts and moved parts stay on the board", () => {
  let circuit = EXAMPLE_CIRCUIT;
  for (const type of Object.keys(PARTS)) circuit = edits.addPart(circuit, type);
  circuit = edits.movePart(circuit, "led1", -500, 5000);
  for (const part of circuit.parts) {
    const { box } = PARTS[part.type];
    assert.ok(part.x + box.left >= 0 && part.x + box.right <= BOARD.width, part.id);
    assert.ok(part.y + box.top >= 0 && part.y + box.bottom <= BOARD.height, part.id);
  }
});

test("a wire is not added twice or from a pin to itself", () => {
  const c = EXAMPLE_CIRCUIT;
  assert.equal(edits.addWire(c, "led1.anode", "led1.anode"), c);
  assert.equal(edits.addWire(c, "resistor1.a", "arduino1.13"), c);
});

test("deleting a part also deletes its wires, and undo brings them back", () => {
  let history = edits.startHistory(EXAMPLE_CIRCUIT);
  history = edits.commit(history, edits.removeItem(history.present, "resistor1"));
  assert.equal(history.present.parts.length, 2);
  assert.deepEqual(history.present.wires.map((w) => w.id), ["wire3"]);
  history = edits.undo(history);
  assert.equal(history.present, EXAMPLE_CIRCUIT);
  assert.equal(edits.undo(history), history);
});

test("damaged saved data is rejected", () => {
  assert.equal(edits.isValidCircuit(EXAMPLE_CIRCUIT), true);
  assert.equal(edits.isValidCircuit(null), false);
  assert.equal(edits.isValidCircuit({ parts: [{ id: "x1", type: "motor", x: 0, y: 0 }], wires: [] }), false);
  assert.equal(edits.isValidCircuit({ parts: [], wires: [{ id: "wire1", from: "a.b", to: "c.d" }] }), false);
});

test("a held button across the LED takes the current, so the LED goes off", () => {
  const circuit = build(
    [...BASIC, "button1"],
    [...GOOD, "led1.anode-button1.a", "button1.b-led1.cathode"],
  );
  assert.deepEqual(litLeds(circuit), ["led1"]);
  assert.deepEqual(litLeds(circuit, { pressed: ["button1"] }), []);
});
