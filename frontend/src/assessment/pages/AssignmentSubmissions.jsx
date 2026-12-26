import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import { getAssignment } from "../assessmentApi.js";
import Message from "../components/Message.jsx";
import ReviewWork from "../components/ReviewWork.jsx";
import { getSubmission, getSubmissionMedia, getSubmissions } from "../submissionApi.js";
import { formatDue } from "../workItems.js";

/** The instructor's read only view of submitted work. There is no grading yet. */
export default function AssignmentSubmissions() {
  const { id } = useParams();
  const [assignment, setAssignment] = useState(null);
  const [rows, setRows] = useState(null);
  const [selected, setSelected] = useState(null);
  const [work, setWork] = useState(null);
  const [error, setError] = useState("");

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
  }, [id]);

  useEffect(() => {
    let active = true;
    setWork(null);
    if (selected !== null) {
      getSubmission(id, selected)
        .then((data) => active && setWork(data))
        .catch((e) => active && setError(e.message));
    }
    return () => {
      active = false;
    };
  }, [id, selected]);

  return (
    <Section
      title="Submitted work"
      subtitle={assignment?.title}
      action={
        <Link className="btn-light" to="/instructor/assignments">
          Back to my assignments
        </Link>
      }
    >
      {error && <Message>{error}</Message>}
      {!error && !rows && <p className="muted">Loading submitted work...</p>}
      {rows && (
        <Card className="space-y-3">
          {rows.length === 0 && <p className="muted">Nobody has submitted yet. Drafts are private to students.</p>}
          {rows.map((row) => (
            <div key={row.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F4F7FE] p-5">
              <div className="min-w-0">
                <h2 className="break-words font-bold">{row.studentName}</h2>
                <p className="muted mt-1">Submitted {formatDue(row.submittedAt)}</p>
              </div>
              <button type="button" className="btn-light" aria-pressed={selected === row.id} onClick={() => setSelected(row.id)}>
                Open work
              </button>
            </div>
          ))}
        </Card>
      )}
      {work && assignment && (
        <Card className="space-y-4">
          <h2 className="text-xl font-bold">{work.studentName}</h2>
          <ReviewWork
            asked={assignment}
            code={work.code}
            explanation={work.explanation}
            media={work.media}
            loadMedia={() => getSubmissionMedia(id, work.id)}
            mediaKey={`${work.id}-${work.submittedAt}`}
          />
        </Card>
      )}
    </Section>
  );
}
