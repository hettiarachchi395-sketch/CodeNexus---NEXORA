/** The numbered buttons: blue is answered, orange is marked for review. */
export default function QuestionNavigator({ questions, answers, current, onSelect }) {
  return (
    <div className="grid grid-cols-5 gap-2">
      {questions.map((question, i) => {
        const answer = answers[question.id];
        const answered = answer.selectedOption !== null;
        const color = answer.markedForReview
          ? "bg-[#FFE2BC] text-[#7A4200]"
          : answered
            ? "bg-[#4F67E8] text-white"
            : "bg-[#E9EFFD] text-[#3D4866]";
        const state = [answered ? "answered" : "not answered", answer.markedForReview && "marked for review"]
          .filter(Boolean)
          .join(", ");
        return (
          <button
            key={question.id}
            type="button"
            aria-label={`Go to question ${i + 1}, ${state}`}
            aria-current={i === current ? "step" : undefined}
            onClick={() => onSelect(i)}
            className={`min-h-[46px] rounded-[10px] border-2 text-[15px] font-bold ${color} ${
              i === current ? "border-[#1B2654]" : "border-transparent"
            }`}
          >
            {i + 1}
          </button>
        );
      })}
    </div>
  );
}
