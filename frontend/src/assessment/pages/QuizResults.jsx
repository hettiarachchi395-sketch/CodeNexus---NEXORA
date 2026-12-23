import { Link } from "react-router-dom";
import { Card } from "../../components/ui.jsx";

export default function QuizResults({ result }) {
  const chosen = (item) =>
    item.selectedOption === null ? "no answer" : item.options[item.selectedOption];

  return (
    <div className="space-y-6 text-[#1B2654]">
      <div>
        <h1 className="text-[32px] font-bold leading-tight tracking-tight">Quiz results</h1>
        <p className="mt-1 break-words text-[15px] text-[#5F6B8C]">{result.title}, marked automatically.</p>
      </div>

      <div className="flex flex-wrap gap-5">
        <section className="flex flex-[1_1_280px] flex-col gap-2.5 rounded-2xl bg-[#4F67E8] p-7 text-white">
          <span className="text-[15px] font-semibold">Your score</span>
          <span className="text-6xl font-bold leading-none tracking-tight">{result.percent}%</span>
          <span className="text-[15px] font-semibold">
            {result.earnedMarks} of {result.totalMarks} marks
          </span>
          <span className="text-[15px]">
            {result.correctCount} of {result.questionCount} correct. You earned {result.xpAwarded} XP.
          </span>
        </section>
        <Card className="min-w-0 flex-[2_1_420px] space-y-4">
          <h2 className="text-lg font-bold">Score by topic</h2>
          {result.topics.map((topic) => (
            <div key={topic.name} className="space-y-1.5">
              <div className="flex flex-wrap justify-between gap-2 text-sm">
                <span>{topic.name}</span>
                <span className="font-semibold">
                  {topic.earnedMarks} of {topic.totalMarks} marks, {topic.percent}%,{" "}
                  {topic.weak ? "needs practice" : "good"}
                </span>
              </div>
              <div className="h-2.5 rounded-full bg-[#E6ECFB]">
                <div
                  className={`h-2.5 rounded-full ${topic.weak ? "bg-[#D9730D]" : "bg-[#4F67E8]"}`}
                  style={{ width: `${topic.percent}%` }}
                />
              </div>
            </div>
          ))}
          <p className="text-sm text-[#5F6B8C]">A topic under {result.weakTopicPercent}% is a weak topic.</p>
        </Card>
      </div>

      <Card className="space-y-3">
        <h2 className="text-lg font-bold">Review your answers</h2>
        {result.review.map((item, i) => (
          <div key={item.id} className="flex flex-wrap items-start gap-x-4 gap-y-2.5 rounded-xl bg-[#F4F7FE] p-4">
            <span
              className={
                "min-w-[74px] rounded-lg px-2.5 py-1 text-center text-[13px] font-semibold " +
                (item.correct ? "bg-[#DDF5E9] text-[#0F6B47]" : "bg-[#FCE8EC] text-[#A81F3A]")
              }
            >
              {item.correct ? "Correct" : "Wrong"}
            </span>
            <div className="min-w-0 flex-[1_1_300px] space-y-1">
              <p className="whitespace-pre-wrap break-words text-[15px] font-semibold">
                {i + 1}. {item.text}
              </p>
              <p className="break-words text-sm text-[#4D5878]">
                You chose: {chosen(item)}.
                {!item.correct && ` Correct answer: ${item.options[item.correctOption]}.`}
              </p>
            </div>
          </div>
        ))}
      </Card>

      <Link className="btn-light" to="/student/quiz">
        Back to quizzes
      </Link>
    </div>
  );
}
