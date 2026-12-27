import { useState } from "react";
import { Card } from "../../components/ui.jsx";
import { saveGrade } from "../assessmentApi.js";
import Message from "./Message.jsx";

/**
 * Marks and feedback for one submission. The total here is only a preview: the server adds up the real one.
 * Give a new "key" for another submission or newer work, so the boxes start again from the saved grade.
 */
export default function GradingPanel({ assignmentId, parts, work, onSaved, onDirty, onReload }) {
  const grade = work.grade ?? null;
  const published = grade?.state === "PUBLISHED";
  const [marks, setMarks] = useState(() =>
    Object.fromEntries(parts.map((part) => [part.id, String(grade?.marks[part.id] ?? "")])),
  );
  const [feedback, setFeedback] = useState(grade?.feedback ?? "");
  const [busy, setBusy] = useState("");
  const [error, setError] = useState(null);
  const [saved, setSaved] = useState("");

  const total = parts.reduce((sum, part) => sum + (Number(marks[part.id]) || 0), 0);
  const max = parts.reduce((sum, part) => sum + part.marks, 0);

  const change = () => {
    setSaved("");
    setError(null);
    onDirty(true);
  };

  const save = async (publish) => {
    setBusy(publish ? "publish" : "draft");
    setError(null);
    setSaved("");
    try {
      const data = await saveGrade(assignmentId, work.id, {
        version: grade?.version ?? null,
        workSubmittedAt: work.submittedAt,
        marks: Object.fromEntries(
          Object.entries(marks)
            .filter(([, value]) => value.trim() !== "")
            .map(([id, value]) => [id, Number(value)]),
        ),
        feedback,
        publish,
      });
      onDirty(false);
      setSaved(publish ? `${work.studentName} can see the grade now.` : "Draft saved. The student cannot see it.");
      onSaved(data);
    } catch (e) {
      setError(e);
    } finally {
      setBusy("");
    }
  };

  return (
    <Card className="min-w-0 flex-[2_1_270px] space-y-3.5">
      <div className="flex items-baseline justify-between gap-3">
        <h2 className="text-lg font-bold">Marks</h2>
        <span className="text-[28px] font-bold text-[#3148C4]">
          {total}
          <span className="text-[15px] text-[#5F6B8C]">/{max}</span>
        </span>
      </div>
      {grade?.state === "WORK_CHANGED" && (
        <Message>
          Work changed, grade again. These are the marks for the earlier work, and the student cannot see them.
        </Message>
      )}
      <fieldset disabled={busy !== ""} className="min-w-0 space-y-3.5">
        {parts.map((part) => (
          <label key={part.id} className="flex items-center justify-between gap-3">
            <span className="min-w-0 break-words text-sm font-medium">{part.name}</span>
            <span className="flex flex-none items-center gap-2 text-sm text-[#5F6B8C]">
              <input
                type="number"
                min="0"
                max={part.marks}
                step="1"
                value={marks[part.id]}
                aria-label={`${part.name} marks`}
                onChange={(e) => {
                  setMarks({ ...marks, [part.id]: e.target.value });
                  change();
                }}
                className="h-11 w-[68px] rounded-[10px] border border-[#CBD6F2] bg-white text-center text-[15px] font-semibold text-[#1B2654]"
              />
              <span className="whitespace-nowrap">of {part.marks}</span>
            </span>
          </label>
        ))}
        <label className="block text-sm font-semibold">
          Feedback
          <textarea
            maxLength={5000}
            placeholder="What went well, and what to improve"
            value={feedback}
            onChange={(e) => {
              setFeedback(e.target.value);
              change();
            }}
            className="field mt-2 min-h-[110px] resize-y font-normal"
          />
        </label>
      </fieldset>
      <div className="flex flex-col gap-2.5">
        <button type="button" className="btn" disabled={busy !== ""} onClick={() => save(true)}>
          {busy === "publish" ? "Saving..." : published ? "Update grade" : "Publish grade"}
        </button>
        {!published && (
          <button type="button" className="btn-light" disabled={busy !== ""} onClick={() => save(false)}>
            {busy === "draft" ? "Saving..." : "Save draft"}
          </button>
        )}
      </div>
      {error && <Message>{error.message}</Message>}
      {error?.status === 409 && (
        <button type="button" className="btn-light" onClick={onReload}>
          Open the work again
        </button>
      )}
      {saved && <Message type="good">{saved}</Message>}
    </Card>
  );
}
