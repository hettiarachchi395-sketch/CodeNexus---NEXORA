// Run and Check buttons, the pin 13 program, the result and the checklist.
import { Check, Play, X } from "lucide-react";
import { PROGRAMS } from "../../lib/circuitParts.js";
import { Card } from "../ui.jsx";

const CHECKLIST = [
  ["power", "Power source added"],
  ["ledPower", "LED gets power"],
  ["resistor", "Resistor protects LED"],
  ["noShort", "No short circuit"],
];

export default function SimulationPanel({
  analysis,
  running,
  showResult,
  hasButton,
  program,
  onProgram,
  onRun,
  onStop,
  onCheck,
}) {
  return (
    <Card>
      <button className="btn w-full" onClick={running ? onStop : onRun}>
        {running ? <X size={17} /> : <Play size={17} />}
        {running ? "Stop" : "Run simulation"}
      </button>
      <button className="btn-light mt-2 w-full" onClick={onCheck}>
        <Check size={17} /> Check circuit
      </button>

      <label className="mt-3 block text-sm font-bold text-[#263970]">
        Arduino program for pin 13
        <select className="field mt-2 font-normal" value={program} onChange={(e) => onProgram(e.target.value)}>
          {PROGRAMS.map((p) => (
            <option key={p.id} value={p.id}>
              {p.label}
            </option>
          ))}
        </select>
      </label>

      <div aria-live="polite">
        {showResult && (
          <>
            <p
              className={
                "mt-4 rounded-xl px-3 py-3 text-sm font-bold " +
                (analysis.ok ? "bg-[#e6f7ee] text-[#167a4f]" : "bg-[#fdecef] text-[#b3364a]")
              }
            >
              {analysis.ok ? "Circuit works" : "Circuit does not work yet"}
            </p>
            {analysis.problem && <p className="mt-3 text-sm leading-6">{analysis.problem}</p>}
            {analysis.warning && (
              <p className="mt-3 rounded-xl bg-[#fff5e0] px-4 py-3 text-sm text-[#8a5a00]">{analysis.warning}</p>
            )}
          </>
        )}
        {running && analysis.ok && hasButton && (
          <p className="muted mt-3">Hold the push button on the board to press it.</p>
        )}
      </div>

      <ul className="mt-4 space-y-2 text-sm">
        {CHECKLIST.map(([key, label]) => {
          const passed = analysis.checks[key];
          const Icon = passed ? Check : X;
          return (
            <li key={key} className={"flex items-center gap-2 " + (passed ? "text-[#167a4f]" : "text-[#b3364a]")}>
              <Icon size={17} aria-label={passed ? "Yes" : "No"} />
              {label}
            </li>
          );
        })}
      </ul>
    </Card>
  );
}
