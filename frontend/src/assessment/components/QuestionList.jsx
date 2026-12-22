import { Card } from "../../components/ui.jsx";

export default function QuestionList({ questions, topics, selected, readOnly, onSelect, onAdd }) {
  const totalMarks = questions.reduce((sum, q) => sum + Number(q.marks), 0);
  const topicName = (id) => topics.find((t) => String(t.id) === id)?.name ?? "No topic";

  return (
    <Card className="flex min-w-0 flex-[1_1_260px] flex-col gap-3">
      <div className="flex items-baseline justify-between">
        <h2 className="panel-title">Questions</h2>
        <span className="muted">{totalMarks} marks</span>
      </div>
      {questions.map((q, i) => (
        <button
          key={i}
          type="button"
          aria-pressed={i === selected}
          onClick={() => onSelect(i)}
          className={
            "rounded-xl border-2 p-4 text-left " +
            (i === selected
              ? "border-[#5069ef] bg-[#eef2ff]"
              : "border-transparent bg-[#F4F7FE]")
          }
        >
          <span className="block break-words text-sm font-semibold">
            {i + 1}. {q.text || "New question"}
          </span>
          <span className="muted mt-1 block">
            {topicName(q.topicId)}, {q.marks || 0} marks
          </span>
        </button>
      ))}
      {!readOnly && (
        <button
          type="button"
          onClick={onAdd}
          className="min-h-[48px] rounded-xl border-2 border-dashed border-[#AEBEF0] text-sm font-semibold text-[#3148C4] hover:bg-[#eef2ff]"
        >
          Add question
        </button>
      )}
    </Card>
  );
}
