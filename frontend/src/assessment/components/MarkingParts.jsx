import { Card } from "../../components/ui.jsx";
import { emptyPart } from "../assignmentForm.js";
import { onlyDigits } from "../quizForm.js";

const MAX_PARTS = 20;

export default function MarkingParts({ parts, readOnly, onChange }) {
  const totalMarks = parts.reduce((sum, p) => sum + Number(p.marks), 0);
  const changePart = (index, change) =>
    onChange(parts.map((p, i) => (i === index ? { ...p, ...change } : p)));

  return (
    <Card className="min-w-0 flex-[2_1_460px]">
      <fieldset disabled={readOnly} className="min-w-0 space-y-3">
        <div className="flex items-baseline justify-between">
          <h2 className="panel-title">Marking parts</h2>
          <span className="muted">{totalMarks} marks</span>
        </div>
        {parts.map((part, i) => (
          <div key={i} className="space-y-3 rounded-xl bg-[#F4F7FE] p-4">
            <div className="flex flex-wrap gap-3">
              <label className="min-w-0 flex-[3_1_200px] text-sm font-semibold">
                Part {i + 1} name
                <input
                  className="field mt-2 !bg-white"
                  maxLength={200}
                  value={part.name}
                  onChange={(e) => changePart(i, { name: e.target.value })}
                />
              </label>
              <label className="min-w-0 flex-[1_1_90px] text-sm font-semibold">
                Marks
                <input
                  className="field mt-2 !bg-white"
                  inputMode="numeric"
                  value={part.marks}
                  onChange={(e) => changePart(i, { marks: onlyDigits(e.target.value) })}
                />
              </label>
            </div>
            <label className="block text-sm font-semibold">
              Description
              <textarea
                className="field mt-2 min-h-[70px] !bg-white"
                maxLength={1000}
                placeholder="What do you look for in this part?"
                value={part.description}
                onChange={(e) => changePart(i, { description: e.target.value })}
              />
            </label>
            {!readOnly && parts.length > 1 && (
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={() => onChange(parts.filter((_, n) => n !== i))}
                  className="min-h-[44px] rounded-xl bg-[#FCE8EC] px-5 text-sm font-semibold text-[#A81F3A]"
                >
                  Delete part {i + 1}
                </button>
              </div>
            )}
          </div>
        ))}
        {!readOnly && parts.length < MAX_PARTS && (
          <button
            type="button"
            onClick={() => onChange([...parts, emptyPart()])}
            className="min-h-[48px] w-full rounded-xl border-2 border-dashed border-[#AEBEF0] text-sm font-semibold text-[#3148C4] hover:bg-[#eef2ff]"
          >
            Add part
          </button>
        )}
      </fieldset>
    </Card>
  );
}
