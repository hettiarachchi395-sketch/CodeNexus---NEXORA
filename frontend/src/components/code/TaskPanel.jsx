import { Card } from "../ui.jsx";

export default function TaskPanel({ tasks, task, done, onSelect, disabled }) {
  return (
    <Card>
      <label className="block font-semibold text-[#263970]">
        Practice task
        <select
          className="field mt-2 font-normal"
          value={task.id}
          onChange={(e) => onSelect(e.target.value)}
          disabled={disabled}
        >
          {tasks.map((t) => (
            <option key={t.id} value={t.id}>
              {t.title}
              {done[t.id] ? " (done)" : ""}
            </option>
          ))}
        </select>
      </label>
      <p className="mt-3 text-[#273967]">{task.text}</p>
    </Card>
  );
}
