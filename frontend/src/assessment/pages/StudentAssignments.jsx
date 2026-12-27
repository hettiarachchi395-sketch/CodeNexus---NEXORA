import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import Message from "../components/Message.jsx";
import { getAssignments } from "../submissionApi.js";
import { formatDue } from "../workItems.js";

const STATES = {
  NOT_STARTED: ["Not started", "bg-[#E3E9FD] text-[#3148C4]", "Start"],
  DRAFT: ["Draft saved", "bg-[#FFE2BC] text-[#7A4200]", "Continue"],
  SUBMITTED: ["Submitted", "bg-[#DDF5E9] text-[#0F6B47]", "View"],
  GRADED: ["Graded", "bg-[#DDF5E9] text-[#0F6B47]", "View"],
  CLOSED: ["Closed", "bg-[#FCE8EC] text-[#A81F3A]", "View"],
};

export default function StudentAssignments() {
  const [assignments, setAssignments] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getAssignments()
      .then((rows) => active && setAssignments(rows))
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, []);

  return (
    <Section title="Assignments" subtitle="You can replace your work until the deadline.">
      {error && <Message>{error}</Message>}
      {!error && !assignments && <p className="muted">Loading assignments...</p>}
      {assignments && (
        <Card className="space-y-3">
          {assignments.length === 0 && <p className="muted">There are no assignments yet.</p>}
          {assignments.map((a) => (
            <div
              key={a.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F4F7FE] p-5"
            >
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-3">
                  <h2 className="break-words font-bold">{a.title}</h2>
                  <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATES[a.state][1]}`}>
                    {STATES[a.state][0]}
                  </span>
                </div>
                <p className="muted mt-1">
                  {a.courseName}, {a.earnedMarks == null ? "" : `${a.earnedMarks} of `}
                  {a.totalMarks} marks, due {formatDue(a.deadline)}
                </p>
              </div>
              <Link
                className={a.state === "NOT_STARTED" || a.state === "DRAFT" ? "btn" : "btn-light"}
                to={`/student/assignments/${a.id}`}
              >
                {STATES[a.state][2]}
              </Link>
            </div>
          ))}
        </Card>
      )}
    </Section>
  );
}
