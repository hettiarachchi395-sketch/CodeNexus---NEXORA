import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import { getAssignment } from "../assessmentApi.js";
import GradingPanel from "../components/GradingPanel.jsx";
import Message from "../components/Message.jsx";
import ReviewWork from "../components/ReviewWork.jsx";
import { getSubmission, getSubmissionMedia, getSubmissions } from "../submissionApi.js";
import { formatDue } from "../workItems.js";

/** How one student stands in the list: the text and its colour. */
const standing = (row, max) =>
  ({
    DRAFT: [`Draft, ${row.total}/${max}`, "text-[#3148C4]"],
    PUBLISHED: [`Graded, ${row.total}/${max}`, "text-[#0F6B47]"],
    WORK_CHANGED: ["Work changed, grade again", "text-[#A81F3A]"],
  })[row.gradeState] ?? ["Waiting", "text-[#8A4B00]"];

/** Submitted work and its grade: students, then the work, then the marks. */
export default function AssignmentSubmissions() {
  const { id } = useParams();
  const [assignment, setAssignment] = useState(null);
  const [rows, setRows] = useState(null);
  const [selected, setSelected] = useState(null);
  const [work, setWork] = useState(null);
  const [error, setError] = useState("");
  // Goes up to open the same work again after the server says it changed.
  const [reload, setReload] = useState(0);
  const [dirty, setDirty] = useState(false);

  useEffect(() => {
    let active = true;
    Promise.all([getAssignment(id), getSubmissions(id)])
      .then(([info, list]) => {
        if (!active) return;
        setAssignment(info);
        setRows(list);
      })
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, [id, reload]);

  useEffect(() => {
    let active = true;
    setWork(null);
    setDirty(false);
    if (selected !== null) {
      getSubmission(id, selected)
        .then((data) => active && setWork(data))
        .catch((e) => active && setError(e.message));
    }
    return () => {
      active = false;
    };
  }, [id, selected, reload]);

  const canLeave = () => !dirty || window.confirm("Leave without saving these marks?");
  const open = (submissionId) => {
    if (submissionId !== selected && canLeave()) setSelected(submissionId);
  };

  const saved = (grade) => {
    setWork((old) => ({ ...old, grade }));
    getSubmissions(id)
      .then(setRows)
      .catch((e) => setError(e.message));
  };

  const max = assignment?.totalMarks;
  const left = rows?.filter((row) => row.gradeState !== "PUBLISHED").length;

  return (
    <Section
      title="Submitted work"
      subtitle={
        assignment && rows ? `${assignment.title}. ${left} of ${rows.length} still to grade.` : assignment?.title
      }
      action={
        <Link
          className="btn-light"
          to="/instructor/assignments"
          onClick={(e) => !canLeave() && e.preventDefault()}
        >
          Back to my assignments
        </Link>
      }
    >
      {error && <Message>{error}</Message>}
      {!error && !rows && <p className="muted">Loading submitted work...</p>}
      {rows && rows.length === 0 && (
        <Card>
          <p className="muted">Nobody has submitted yet. Drafts are private to students.</p>
        </Card>
      )}
      {assignment && rows && rows.length > 0 && (
        <div className="flex flex-wrap items-start gap-5">
          <Card className="min-w-0 flex-[1_1_210px] space-y-2">
            <h2 className="text-lg font-bold">Students</h2>
            {rows.map((row) => {
              const [state, colour] = standing(row, max);
              const on = selected === row.id;
              return (
                <button
                  key={row.id}
                  type="button"
                  aria-pressed={on}
                  onClick={() => open(row.id)}
                  className={`flex w-full flex-col gap-1 rounded-xl border-2 px-3.5 py-3 text-left ${
                    on ? "border-[#4F67E8] bg-[#EEF2FF]" : "border-transparent bg-[#F4F7FE]"
                  }`}
                >
                  <span className="break-words text-sm font-semibold">{row.studentName}</span>
                  <span className={`text-[13px] font-medium ${colour}`}>{state}</span>
                  <span className="text-xs text-[#5F6B8C]">Submitted {formatDue(row.submittedAt)}</span>
                </button>
              );
            })}
          </Card>
          {selected === null && <p className="muted min-w-0 flex-[5_1_400px]">Choose a student to see their work.</p>}
          {selected !== null && !work && !error && <p className="muted min-w-0 flex-[5_1_400px]">Loading work...</p>}
          {work && (
            <>
              <Card className="min-w-0 flex-[3_1_400px] space-y-4">
                <h2 className="break-words text-lg font-bold">{work.studentName}</h2>
                <ReviewWork
                  asked={assignment}
                  code={work.code}
                  explanation={work.explanation}
                  media={work.media}
                  loadMedia={() => getSubmissionMedia(id, work.id)}
                  mediaKey={`${work.id}-${work.submittedAt}`}
                />
              </Card>
              <GradingPanel
                key={`${work.id}-${work.submittedAt}-${reload}`}
                assignmentId={id}
                parts={assignment.parts}
                work={work}
                onSaved={saved}
                onDirty={setDirty}
                onReload={() => setReload((n) => n + 1)}
              />
            </>
          )}
        </div>
      )}
    </Section>
  );
}
