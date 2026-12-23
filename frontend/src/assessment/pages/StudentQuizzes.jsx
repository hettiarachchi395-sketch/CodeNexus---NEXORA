import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import Message from "../components/Message.jsx";
import { getQuizzes, startAttempt } from "../studentApi.js";
import TakeQuiz from "./TakeQuiz.jsx";

const STATES = {
  NOT_STARTED: ["Not started", "bg-[#E3E9FD] text-[#3148C4]"],
  IN_PROGRESS: ["In progress", "bg-[#FFE2BC] text-[#7A4200]"],
  SUBMITTED: ["Submitted", "bg-[#DDF5E9] text-[#0F6B47]"],
  CLOSED: ["Closed", "bg-[#FCE8EC] text-[#A81F3A]"],
};

const formatDeadline = (iso) =>
  new Date(iso).toLocaleString([], { dateStyle: "medium", timeStyle: "short" });

/** The open quiz is kept in the address (?quiz=5), so a refresh returns to it. */
export default function StudentQuizzes({ onResult }) {
  const [params] = useSearchParams();
  const quizId = params.get("quiz");
  return quizId ? <TakeQuiz key={quizId} quizId={quizId} onResult={onResult} /> : <QuizCards />;
}

function QuizCards() {
  const [, setParams] = useSearchParams();
  const [quizzes, setQuizzes] = useState(null);
  const [starting, setStarting] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getQuizzes()
      .then((rows) => active && setQuizzes(rows))
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, []);

  const start = async (id) => {
    setStarting(id);
    setError("");
    try {
      await startAttempt(id);
      setParams({ quiz: id });
    } catch (e) {
      setError(e.message);
      setStarting(null);
    }
  };

  return (
    <Section title="Quizzes" subtitle="You get one attempt for each quiz. The timer starts when you press Start.">
      {error && <Message>{error}</Message>}
      {!error && !quizzes && <p className="muted">Loading quizzes...</p>}
      {quizzes && (
        <Card className="space-y-3">
          {quizzes.length === 0 && <p className="muted">There are no quizzes yet.</p>}
          {quizzes.map((q) => (
            <div
              key={q.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[#F4F7FE] p-5"
            >
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-3">
                  <h2 className="break-words font-bold">{q.title}</h2>
                  <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATES[q.state][1]}`}>
                    {STATES[q.state][0]}
                  </span>
                </div>
                <p className="muted mt-1">
                  {q.courseName}, {q.questionCount} {q.questionCount === 1 ? "question" : "questions"},{" "}
                  {q.earnedMarks === null ? `${q.totalMarks} marks` : `${q.earnedMarks} of ${q.totalMarks} marks`},{" "}
                  {q.timeLimitMinutes} {q.timeLimitMinutes === 1 ? "minute" : "minutes"}, due{" "}
                  {formatDeadline(q.deadline)}
                </p>
              </div>
              {q.state === "NOT_STARTED" && (
                <button type="button" className="btn" disabled={starting !== null} onClick={() => start(q.id)}>
                  {starting === q.id ? "Starting..." : "Start"}
                </button>
              )}
              {q.state === "IN_PROGRESS" && (
                <Link className="btn" to={`?quiz=${q.id}`}>
                  Continue
                </Link>
              )}
              {q.state === "SUBMITTED" && (
                <Link className="btn-light" to={`?quiz=${q.id}`}>
                  View results
                </Link>
              )}
            </div>
          ))}
        </Card>
      )}
    </Section>
  );
}
