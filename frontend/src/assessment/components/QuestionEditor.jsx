import { Card } from "../../components/ui.jsx";
import { onlyDigits } from "../quizForm.js";

export default function QuestionEditor({
  number,
  question,
  topics,
  readOnly,
  canDelete,
  onChange,
  onDelete,
}) {
  const setOption = (index, value) =>
    onChange({ options: question.options.map((o, i) => (i === index ? value : o)) });

  return (
    <Card className="min-w-0 flex-[2_1_460px]">
      <fieldset disabled={readOnly} className="min-w-0 space-y-5">
        <h2 className="panel-title">Question {number}</h2>
        <label className="block text-sm font-semibold">
          Question text
          <textarea
            className="field mt-2 min-h-[88px]"
            maxLength={2000}
            placeholder="Write the question"
            value={question.text}
            onChange={(e) => onChange({ text: e.target.value })}
          />
        </label>
        <div className="flex flex-wrap gap-4">
          <label className="min-w-0 flex-[2_1_200px] text-sm font-semibold">
            Topic
            <select
              className="field mt-2"
              value={question.topicId}
              onChange={(e) => onChange({ topicId: e.target.value })}
            >
              <option value="">
                {topics.length ? "Choose a topic" : "Choose a course first"}
              </option>
              {topics.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </select>
          </label>
          <label className="min-w-0 flex-[1_1_100px] text-sm font-semibold">
            Marks
            <input
              className="field mt-2"
              inputMode="numeric"
              value={question.marks}
              onChange={(e) => onChange({ marks: onlyDigits(e.target.value) })}
            />
          </label>
        </div>
        <fieldset className="min-w-0 space-y-3">
          <legend className="text-sm font-semibold">Answers. Select the correct one.</legend>
          {question.options.map((option, i) => {
            const correct = question.correctOption === i;
            return (
              <div
                key={i}
                className={
                  "flex items-center gap-3 rounded-xl py-1.5 pl-4 pr-2 " +
                  (correct ? "bg-[#DDF5E9]" : "bg-[#F4F7FE]")
                }
              >
                <input
                  type="radio"
                  name="correct-answer"
                  className="h-5 w-5 flex-none accent-[#0F6B47]"
                  aria-label={`Answer ${i + 1} is correct`}
                  checked={correct}
                  onChange={() => onChange({ correctOption: i })}
                />
                <input
                  className="field min-w-0 !bg-white"
                  aria-label={`Answer ${i + 1}`}
                  placeholder="Answer text"
                  maxLength={500}
                  value={option}
                  onChange={(e) => setOption(i, e.target.value)}
                />
                <span className="w-[58px] flex-none text-xs font-semibold text-[#0F6B47]">
                  {correct && "Correct"}
                </span>
              </div>
            );
          })}
        </fieldset>
        {!readOnly && (
          <div className="flex justify-end">
            <button
              type="button"
              disabled={!canDelete}
              onClick={onDelete}
              className="min-h-[46px] rounded-xl bg-[#FCE8EC] px-5 text-sm font-semibold text-[#A81F3A]"
            >
              Delete question
            </button>
          </div>
        )}
      </fieldset>
    </Card>
  );
}
