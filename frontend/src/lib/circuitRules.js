// The circuit rules. No React here, so they can be tested with Node.
//
// Idea: pins joined by wires are one "point". A resistor, LED or button is a
// bridge between two points. Current flows if we can walk from the + side of a
// power source, over bridges, back to the - side of the SAME source.
//
// This is a simple school model, not a full electrical simulation.

import { pinId } from "./circuitParts.js";

const RESISTOR_OHMS = 220;
const LED_VOLTS = 2; // a red LED uses about 2 V
const LED_MAX_MILLIAMPS = 20;

// Gives a function that tells which point a pin belongs to.
function joinPins(wires) {
  const parent = new Map();
  const find = (pin) => {
    let p = pin;
    while (parent.has(p)) p = parent.get(p);
    return p;
  };
  for (const wire of wires) {
    const a = find(wire.from);
    const b = find(wire.to);
    if (a !== b) parent.set(a, b);
  }
  return find;
}

function findSources(parts, point) {
  const sources = [];
  for (const part of parts) {
    const at = (pin) => point(pinId(part.id, pin));
    if (part.type === "arduino") {
      sources.push({ id: "pin13", volts: 5, plus: at("13"), minus: at("gnd") });
      sources.push({ id: "5v", volts: 5, plus: at("5v"), minus: at("gnd") });
    }
    if (part.type === "battery") {
      sources.push({ id: "battery", volts: 9, plus: at("plus"), minus: at("minus") });
    }
  }
  return sources;
}

// A button that is not pressed is not a bridge.
function findBridges(parts, point, pressed) {
  const ends = { resistor: ["a", "b"], button: ["a", "b"], led: ["anode", "cathode"] };
  return parts
    .filter((part) => ends[part.type])
    .filter((part) => part.type !== "button" || pressed === "all" || pressed.includes(part.id))
    .map((part) => ({
      id: part.id,
      type: part.type,
      a: point(pinId(part.id, ends[part.type][0])),
      b: point(pinId(part.id, ends[part.type][1])),
    }));
}

// All points that can be reached from "start".
function reach(start, bridges) {
  const seen = new Set([start]);
  const todo = [start];
  while (todo.length) {
    const here = todo.pop();
    for (const bridge of bridges) {
      const next = bridge.a === here ? bridge.b : bridge.b === here ? bridge.a : null;
      if (next !== null && !seen.has(next)) {
        seen.add(next);
        todo.push(next);
      }
    }
  }
  return seen;
}

// Every way from + to - that never visits the same point twice.
function findPaths(source, bridges) {
  const paths = [];
  const walk = (here, seen, steps) => {
    if (here === source.minus) {
      paths.push({ source, steps });
      return;
    }
    for (const bridge of bridges) {
      for (const [from, to, forward] of [[bridge.a, bridge.b, true], [bridge.b, bridge.a, false]]) {
        if (from === here && !seen.has(to)) {
          walk(to, new Set(seen).add(to), [...steps, { ...bridge, forward }]);
        }
      }
    }
  };
  if (source.plus !== source.minus) walk(source.plus, new Set([source.plus]), []);
  return paths;
}

const ledsIn = (path) => path.steps.filter((s) => s.type === "led");
const resistorsIn = (path) => path.steps.filter((s) => s.type === "resistor").length;
// Current only goes through an LED from + to -.
const rightWay = (path) => ledsIn(path).every((s) => s.forward);

function findShort(sources, bridges) {
  // Only buttons let current through with nothing to slow it down.
  const buttons = bridges.filter((b) => b.type === "button");
  for (const source of sources) {
    if (reach(source.plus, buttons).has(source.minus)) {
      return "Short circuit: power goes straight back to ground with no resistor or LED in the way.";
    }
  }
  for (const first of sources) {
    for (const second of sources) {
      if (first !== second && reach(first.plus, buttons).has(second.plus)) {
        return "Short circuit: two power pins are joined together. Use only one of them at that point.";
      }
    }
  }
  return null;
}

function openMessage(led, name, sources, bridges) {
  const others = bridges.filter((b) => b.id !== led.id);
  const fromLeg = (leg) => reach(leg, others);
  const hasPower = sources.some((s) => fromLeg(led.a).has(s.plus));
  const hasGround = sources.some((s) => fromLeg(led.b).has(s.minus));
  if (!hasGround && hasPower) return `Open circuit: the ${name} - leg has no wire to ground (GND).`;
  if (!hasPower && hasGround) return `Open circuit: the ${name} + leg has no wire to power (13, 5V or battery +).`;
  if (!hasPower && !hasGround) return `Open circuit: the ${name} is not wired to power and ground.`;
  return `Open circuit: the current from the ${name} cannot get back to the same power source.`;
}

// Looks at one LED and says whether it works.
function checkLed(led, name, sources, bridges, paths) {
  const fail = (problem, hasPower = false) => ({ problem, hasPower, sources: [] });

  if (led.a === led.b) return fail(`Short circuit: a wire joins both legs of the ${name}.`);

  const through = paths.filter((p) => p.steps.some((s) => s.id === led.id));
  const good = through.filter(rightWay);

  if (!good.length) {
    const backwards = through.some((p) => p.steps.some((s) => s.id === led.id && !s.forward));
    if (backwards) return fail(`Backwards LED: turn the wires around. The ${name} + leg must face the power.`);
    return fail(openMessage(led, name, sources, bridges));
  }
  if (good.some((p) => resistorsIn(p) === 0)) {
    return fail(`Missing resistor: add a 220Ω resistor in line with the ${name}, or it can burn out.`, true);
  }

  const enough = good.filter((p) => p.source.volts > ledsIn(p).length * LED_VOLTS);
  if (!enough.length) return fail(`Not enough voltage: there are too many LEDs in one line with the ${name}.`);

  const milliamps = Math.max(
    ...enough.map(
      (p) => ((p.source.volts - ledsIn(p).length * LED_VOLTS) / (resistorsIn(p) * RESISTOR_OHMS)) * 1000,
    ),
  );
  return {
    problem: null,
    hasPower: true,
    sources: [...new Set(enough.map((p) => p.source.id))],
    warning:
      milliamps > LED_MAX_MILLIAMPS
        ? `About ${Math.round(milliamps)} mA goes through the ${name}. That is more than ${LED_MAX_MILLIAMPS} mA, so add a second resistor in line.`
        : null,
  };
}

/**
 * pressed: "all" (used to check the wiring) or a list of button ids held down.
 * The result's "leds" says which power sources can light each LED.
 */
export function analyseCircuit({ parts, wires }, pressed = "all") {
  const point = joinPins(wires);
  const sources = findSources(parts, point);
  const bridges = findBridges(parts, point, pressed);
  const paths = sources.flatMap((source) => findPaths(source, bridges));

  const leds = bridges.filter((b) => b.type === "led");
  const results = leds.map((led, i) =>
    checkLed(led, leds.length > 1 ? `LED ${i + 1}` : "LED", sources, bridges, paths),
  );

  const short = findShort(sources, bridges);
  const shortedLed = leds.some((led) => led.a === led.b);

  let problem = null;
  if (!sources.length) problem = "No power: add an Arduino UNO or a battery.";
  else if (short) problem = short;
  else if (!leds.length) problem = "No LED: add an LED so the circuit has something to light.";
  else problem = results.find((r) => r.problem)?.problem ?? null;

  // While it is held, a button across an LED carries the current past the LED.
  const held = pressed === "all" ? [] : bridges.filter((b) => b.type === "button");
  const skipped = (led) => reach(led.a, held).has(led.b);

  const powered = !short && leds.length > 0 && results.every((r) => r.hasPower);

  return {
    ok: problem === null,
    problem,
    warning: problem ? null : results.find((r) => r.warning)?.warning ?? null,
    checks: {
      power: sources.length > 0,
      ledPower: powered,
      resistor: powered && results.every((r) => !r.problem?.startsWith("Missing resistor")),
      noShort: !short && !shortedLed,
    },
    leds: Object.fromEntries(leds.map((led, i) => [led.id, skipped(led) ? [] : results[i].sources])),
  };
}

/**
 * Which LEDs are lit right now. Nothing lights unless the wiring passes the check.
 * pin13High says whether the Arduino program has pin 13 switched on.
 */
export function litLeds(circuit, { pressed = [], pin13High = true } = {}) {
  if (!analyseCircuit(circuit).ok) return [];
  const now = analyseCircuit(circuit, pressed);
  return Object.entries(now.leds)
    .filter(([, sources]) => sources.some((id) => id !== "pin13" || pin13High))
    .map(([id]) => id);
}
