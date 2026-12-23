import { Card } from "../../components/ui.jsx";

export default function AssignmentDetailsForm({ assignment, courses, onChange }) {
  return (
    <Card className="flex flex-wrap gap-4">
      <label className="min-w-0 flex-[2_1_240px] text-sm font-semibold">
        Assignment title
        <input
          className="field mt-2"
          maxLength={200}
          value={assignment.title}
          onChange={(e) => onChange({ title: e.target.value })}
        />
      </label>
      <label className="min-w-0 flex-[1_1_180px] text-sm font-semibold">
        Course
        <select
          className="field mt-2"
          value={assignment.courseId}
          onChange={(e) => onChange({ courseId: e.target.value })}
        >
          <option value="">Choose a course</option>
          {courses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </label>
      <label className="min-w-0 flex-[1_1_200px] text-sm font-semibold">
        Deadline
        <input
          className="field mt-2"
          type="datetime-local"
          value={assignment.deadline}
          onChange={(e) => onChange({ deadline: e.target.value })}
        />
      </label>
      <label className="block w-full text-sm font-semibold">
        Instructions
        <textarea
          className="field mt-2 min-h-[120px]"
          maxLength={5000}
          placeholder="What should students make or do?"
          value={assignment.instructions}
          onChange={(e) => onChange({ instructions: e.target.value })}
        />
      </label>
    </Card>
  );
}
