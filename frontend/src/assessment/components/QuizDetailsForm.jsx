import { Card } from "../../components/ui.jsx";
import { onlyDigits } from "../quizForm.js";

export default function QuizDetailsForm({ quiz, courses, onChange, onCourseChange }) {
  return (
    <Card className="flex flex-wrap gap-4">
      <label className="min-w-0 flex-[2_1_240px] text-sm font-semibold">
        Quiz title
        <input
          className="field mt-2"
          maxLength={200}
          value={quiz.title}
          onChange={(e) => onChange({ title: e.target.value })}
        />
      </label>
      <label className="min-w-0 flex-[1_1_180px] text-sm font-semibold">
        Course
        <select
          className="field mt-2"
          value={quiz.courseId}
          onChange={(e) => onCourseChange(e.target.value)}
        >
          <option value="">Choose a course</option>
          {courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </label>
      <label className="min-w-0 flex-[1_1_110px] text-sm font-semibold">
        Minutes
        <input
          className="field mt-2"
          inputMode="numeric"
          value={quiz.timeLimitMinutes}
          onChange={(e) => onChange({ timeLimitMinutes: onlyDigits(e.target.value) })}
        />
      </label>
      <label className="min-w-0 flex-[1_1_200px] text-sm font-semibold">
        Deadline
        <input
          className="field mt-2"
          type="datetime-local"
          value={quiz.deadline}
          onChange={(e) => onChange({ deadline: e.target.value })}
        />
      </label>
    </Card>
  );
}
