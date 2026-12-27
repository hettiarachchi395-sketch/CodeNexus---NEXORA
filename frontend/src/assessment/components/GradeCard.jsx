import { Card } from "../../components/ui.jsx";

/** The student's published marks and feedback. */
export default function GradeCard({ grade, totalMarks }) {
  return (
    <Card className="min-w-0 flex-[1_1_100%] space-y-3.5">
      <div className="flex flex-wrap items-baseline justify-between gap-3">
        <h2 className="text-lg font-bold">Your marks</h2>
        <span className="text-[28px] font-bold text-[#3148C4]">
          {grade.total}
          <span className="text-[15px] text-[#5F6B8C]">/{totalMarks}</span>
        </span>
      </div>
      {grade.parts.map((part, index) => (
        <div key={index} className="flex justify-between gap-4 rounded-xl bg-[#F4F7FE] p-4 text-sm font-semibold">
          <span className="min-w-0 break-words">{part.name}</span>
          <span className="flex-none text-[#3148C4]">
            {part.earned} of {part.marks}
          </span>
        </div>
      ))}
      <div className="space-y-1.5">
        <h3 className="text-sm font-semibold">Feedback</h3>
        <p className="whitespace-pre-wrap break-words text-[15px] leading-relaxed text-[#3D4866]">
          {grade.feedback || "No written feedback"}
        </p>
      </div>
    </Card>
  );
}
