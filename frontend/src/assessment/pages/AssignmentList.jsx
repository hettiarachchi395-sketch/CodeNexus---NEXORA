import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import { getMyAssignments } from "../assessmentApi.js";
import Message from "../components/Message.jsx";
import StatusTag from "../components/StatusTag.jsx";

const formatDeadline = (iso) =>
  iso
    ? "due " + new Date(iso).toLocaleString([], { dateStyle: "medium", timeStyle: "short" })
    : "no deadline";

export default function AssignmentList() {
  const [assignments, setAssignments] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getMyAssignments()
      .then((rows) => active && setAssignments(rows))
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, []);

  return (
    <Section
      title="My assignments"
      subtitle="Finish your drafts and publish them for your students."
      action={
        <Link className="btn" to="/instructor/create-assignment">
          Create assignment
        </Link>
      }
    >
      {error && <Message>{error}</Message>}
      {!error && !assignments && <p className="muted">Loading assignments...</p>}
      {assignments && (
        <Card className="space-y-3">
          {assignments.length === 0 && <p className="muted">You have no assignments yet.</p>}
          {assignments.map((a) => (
            <div
              key={a.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F4F7FE] p-5"
            >
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-3">
                  <h2 className="break-words font-bold">{a.title}</h2>
                  <StatusTag status={a.status} />
                </div>
                <p className="muted mt-1">
                  {a.courseName}, {a.partCount} {a.partCount === 1 ? "part" : "parts"}, {a.totalMarks}{" "}
                  marks, {formatDeadline(a.deadline)}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                {a.status === "PUBLISHED" && (
                  <Link className="btn" to={`/instructor/assignments/${a.id}/submissions`}>
                    View work
                  </Link>
                )}
                <Link className="btn-light" to={`/instructor/assignments/${a.id}`}>
                  {a.status === "DRAFT" ? "Edit" : "View"}
                </Link>
              </div>
            </div>
          ))}
        </Card>
      )}
    </Section>
  );
}
