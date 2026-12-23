import { Card } from "../../components/ui.jsx";

const CHOICES = [
  ["needsCode", "Code"],
  ["needsExplanation", "Written explanation"],
  ["needsMedia", "Photo or video"],
];

export default function HandInChoices({ assignment, readOnly, onChange }) {
  return (
    <Card className="min-w-0 flex-[1_1_240px]">
      <fieldset disabled={readOnly} className="min-w-0 space-y-3">
        <legend className="panel-title mb-3">What students hand in</legend>
        <p className="muted">Choose at least one.</p>
        {CHOICES.map(([field, label]) => (
          <label
            key={field}
            className="flex min-h-[48px] items-center gap-3 rounded-xl bg-[#F4F7FE] px-4 text-sm font-semibold"
          >
            <input
              type="checkbox"
              className="h-5 w-5 flex-none accent-[#4F67E8]"
              checked={assignment[field]}
              onChange={(e) => onChange({ [field]: e.target.checked })}
            />
            {label}
          </label>
        ))}
        {assignment.needsCode && (
          <label className="block text-sm font-semibold">
            Code language
            <select
              className="field mt-2"
              value={assignment.codeLanguage}
              onChange={(e) => onChange({ codeLanguage: e.target.value })}
            >
              <option value="">Choose a language</option>
              <option value="PYTHON">Python</option>
              <option value="CPP">C++</option>
            </select>
          </label>
        )}
      </fieldset>
    </Card>
  );
}
