import { useEffect, useState } from "react";
import { Trash2, Undo2 } from "lucide-react";
import { usePersist } from "../app/storage.js";
import { Card, Section } from "../components/ui.jsx";
import CircuitBoard from "../components/circuit/CircuitBoard.jsx";
import PartsPanel from "../components/circuit/PartsPanel.jsx";
import SimulationPanel from "../components/circuit/SimulationPanel.jsx";
import SaveStatus from "../components/SaveStatus.jsx";
import * as edits from "../lib/circuitEdits.js";
import { EXAMPLE_CIRCUIT, PROGRAMS } from "../lib/circuitParts.js";
import { analyseCircuit, litLeds } from "../lib/circuitRules.js";
import { useSavedWork } from "../lib/useSavedWork.js";

export default function Circuit() {
  // "saved" is the copy kept in the browser. "history" is what we work on.
  const [saved, setSaved] = usePersist("nexora-circuit", EXAMPLE_CIRCUIT);
  const [history, setHistory] = useState(() =>
    edits.startHistory(edits.isValidCircuit(saved) ? saved : EXAMPLE_CIRCUIT),
  );
  const [savedProgram, setProgram] = usePersist("nexora-circuit-program", PROGRAMS[0].id);
  const [selected, setSelected] = useState(null); // A part or wire id.
  const [pendingPin, setPendingPin] = useState(null); // The first pin of a new wire.
  const [running, setRunning] = useState(false);
  const [showResult, setShowResult] = useState(false);
  const [pressed, setPressed] = useState([]); // Push buttons held down.
  const [pin13High, setPin13High] = useState(true);

  const circuit = history.present;
  const program = PROGRAMS.some((p) => p.id === savedProgram) ? savedProgram : PROGRAMS[0].id;
  const analysis = analyseCircuit(circuit);
  const litIds = running ? litLeds(circuit, { pressed, pin13High: program === "on" || pin13High }) : [];

  useEffect(() => {
    setSaved(circuit);
  }, [circuit, setSaved]);

  // The circuit and its program are also saved on the server.
  const { status: saveStatus, touch } = useSavedWork({
    circuit: {
      read: () => ({ parts: circuit.parts, wires: circuit.wires, program }),
      apply: (work) => {
        const next = { parts: work.parts, wires: work.wires };
        if (!edits.isValidCircuit(next)) return;
        setHistory(edits.startHistory(next));
        setProgram(work.program);
        setSelected(null);
        setPendingPin(null);
      },
    },
  });

  // The blink program: pin 13 is on for one second, then off for one second.
  useEffect(() => {
    setPin13High(true);
    if (!running || program !== "blink") return undefined;
    const timer = setInterval(() => setPin13High((high) => !high), 1000);
    return () => clearInterval(timer);
  }, [running, program]);

  // Letting go anywhere releases the push button.
  useEffect(() => {
    const release = () => setPressed((old) => (old.length ? [] : old));
    window.addEventListener("pointerup", release);
    window.addEventListener("pointercancel", release);
    return () => {
      window.removeEventListener("pointerup", release);
      window.removeEventListener("pointercancel", release);
    };
  }, []);

  const clearSelection = () => {
    setSelected(null);
    setPendingPin(null);
  };

  const change = (edit) => {
    if (edit(circuit) !== circuit) touch("circuit");
    setHistory((h) => edits.commit(h, edit(h.present)));
  };

  const deleteSelected = () => {
    if (!selected) return;
    change((c) => edits.removeItem(c, selected));
    clearSelection();
  };

  const undo = () => {
    setHistory(edits.undo);
    touch("circuit");
    clearSelection();
  };

  // Delete or Backspace removes the selection, Escape cancels it.
  useEffect(() => {
    const onKey = (event) => {
      if (event.target.closest?.("input, select, textarea")) return;
      if (event.key === "Delete" || event.key === "Backspace") deleteSelected();
      if (event.key === "Escape") clearSelection();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  // Load example and Clear start a fresh lesson. Both can be undone.
  const replace = (next) => {
    change(() => next);
    clearSelection();
    setRunning(false);
    setShowResult(false);
  };

  const clickPin = (pin) => {
    setSelected(null);
    if (!pendingPin) {
      setPendingPin(pin);
      return;
    }
    change((c) => edits.addWire(c, pendingPin, pin));
    setPendingPin(null);
  };

  const press = (id, down) =>
    setPressed((old) => {
      if (down) return old.includes(id) ? old : [...old, id];
      return old.filter((other) => other !== id);
    });

  const run = () => {
    clearSelection();
    setRunning(true);
    setShowResult(true);
  };

  const stop = () => {
    setRunning(false);
    setPressed([]);
  };

  const actions = (
    <div className="flex flex-wrap items-center gap-2">
      <SaveStatus status={saveStatus} />
      <button className="btn-light" onClick={undo} disabled={!history.past.length}>
        <Undo2 size={17} /> Undo
      </button>
      <button className="btn-light" onClick={deleteSelected} disabled={!selected}>
        <Trash2 size={17} /> Delete
      </button>
      <button className="btn-light" onClick={() => replace(EXAMPLE_CIRCUIT)}>
        Load example
      </button>
      <button className="btn-light" onClick={() => replace(edits.EMPTY_CIRCUIT)} disabled={!circuit.parts.length}>
        Clear
      </button>
    </div>
  );

  return (
    <Section
      title="Circuit lab"
      subtitle="Select one pin, then another, to join them with a wire. Drag a part to move it."
      action={actions}
    >
      <div className="grid items-start gap-4 xl:grid-cols-[180px_minmax(0,1fr)_250px]">
        <PartsPanel
          circuit={circuit}
          onAdd={(type) => {
            change((c) => edits.addPart(c, type));
            clearSelection();
          }}
        />
        <Card className="min-w-0 overflow-x-auto !p-0">
          <CircuitBoard
            circuit={circuit}
            litIds={litIds}
            running={running}
            pressed={pressed}
            selected={selected}
            pendingPin={pendingPin}
            onSelect={(id) => {
              setSelected(id);
              setPendingPin(null);
            }}
            onPin={clickPin}
            onMove={(id, x, y) => change((c) => edits.movePart(c, id, x, y))}
            onPress={press}
          />
        </Card>
        <SimulationPanel
          analysis={analysis}
          running={running}
          showResult={showResult}
          hasButton={circuit.parts.some((p) => p.type === "button")}
          program={program}
          onProgram={(id) => {
            setProgram(id);
            touch("circuit");
          }}
          onRun={run}
          onStop={stop}
          onCheck={() => setShowResult(true)}
        />
      </div>
    </Section>
  );
}
