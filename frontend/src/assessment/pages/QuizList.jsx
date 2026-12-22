import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import { getMyQuizzes } from "../assessmentApi.js";
import Message from "../components/Message.jsx";
import StatusTag from "../components/StatusTag.jsx";

const formatDeadline = (iso) =>
  iso
    ? "due " + new Date(iso).toLocaleString([], { dateStyle: "medium", timeStyle: "short" })
    : "no deadline";

export default function QuizList() {
  const [quizzes, setQuizzes] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getMyQuizzes()
      .then((rows) => active && setQuizzes(rows))
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, []);

  return (
    <Section
      title="My quizzes"
      subtitle="Finish your drafts and publish them for your students."
      action={
        <Link className="btn" to="/instructor/create-quiz">
          Create quiz
        </Link>
      }
    >
      {error && <Message>{error}</Message>}
      {!error && !quizzes && <p className="muted">Loading quizzes...</p>}
      {quizzes && (
        <Card className="space-y-3">
          {quizzes.length === 0 && <p className="muted">You have no quizzes yet.</p>}
          {quizzes.map((q) => (
            <div
              key={q.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F4F7FE] p-5"
            >
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-3">
                  <h2 className="break-words font-bold">{q.title}</h2>
                  <StatusTag status={q.status} />
                </div>
                <p className="muted mt-1">
                  {q.courseName}, {q.questionCount}{" "}
                  {q.questionCount === 1 ? "question" : "questions"}, {q.totalMarks} marks,{" "}
                  {formatDeadline(q.deadline)}
                </p>
              </div>
              <Link className="btn-light" to={`/instructor/quizzes/${q.id}`}>
                {q.status === "DRAFT" ? "Edit" : "View"}
              </Link>
            </div>
          ))}
        </Card>
      )}
    </Section>
  );
}
