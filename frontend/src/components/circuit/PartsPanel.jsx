// The list of parts. Clicking one puts it on the board.
import { canAdd } from "../../lib/circuitEdits.js";
import { PARTS } from "../../lib/circuitParts.js";
import { Card } from "../ui.jsx";

export default function PartsPanel({ circuit, onAdd }) {
  return (
    <Card>
      <h2 className="font-bold text-[#263970]">Parts</h2>
      <div className="mt-3 flex flex-wrap gap-2 xl:flex-col">
        {Object.entries(PARTS).map(([type, part]) => {
          const allowed = canAdd(circuit, type);
          return (
            <button
              key={type}
              className="btn-light !justify-start !px-3 text-sm"
              onClick={() => onAdd(type)}
              disabled={!allowed}
              title={allowed ? `Add ${part.label}` : `The board already has one ${part.label}`}
            >
              {part.label}
            </button>
          );
        })}
      </div>
    </Card>
  );
}
