import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Message from "../components/Message.jsx";
import TopicScoresCard from "../components/TopicScoresCard.jsx";
import { getQuizzes, getTopicScores, startAttempt } from "../studentApi.js";
import { FILTERS, filterWorkItems, formatDue, nextOpenQuiz, quizToWorkItem, sortWorkItems } from "../workItems.js";

const STATUS_STYLES = {
  "To do": "bg-[#FFF0DC] text-[#8A4B00]",
  "In progress": "bg-[#FFE2BC] text-[#7A4200]",
  Submitted: "bg-[#E3E9FD] text-[#3148C4]",
  Closed: "bg-[#FCE8EC] text-[#A81F3A]",
};

const BUTTON =
  "inline-flex min-h-[44px] min-w-[96px] items-center justify-center rounded-[10px] px-4 text-sm font-semibold disabled:opacity-60";
const PRIMARY = `${BUTTON} bg-[#5069ef] text-white`;
const LIGHT = `${BUTTON} bg-[#E3E9FD] text-[#3148C4]`;

/** The quiz screen itself lives at /student/quiz. */
const quizPath = (id) => `/student/quiz?quiz=${id}`;

export default function AssessmentDashboard() {
  const navigate = useNavigate();
  const [quizzes, setQuizzes] = useState(null);
  const [scores, setScores] = useState(null);
  const [listError, setListError] = useState("");
  const [scoresError, setScoresError] = useState("");
  const [startError, setStartError] = useState("");
  const [starting, setStarting] = useState(null);
  const [filter, setFilter] = useState("all");
  const [search, setSearch] = useState("");

  useEffect(() => {
    let active = true;
    getQuizzes()
      .then((rows) => active && setQuizzes(rows))
      .catch((e) => active && setListError(e.message));
    getTopicScores()
      .then((data) => active && setScores(data))
      .catch((e) => active && setScoresError(e.message));
    return () => {
      active = false;
    };
  }, []);

  const start = async (id) => {
    setStarting(id);
    setStartError("");
    try {
      await startAttempt(id);
      navigate(quizPath(id));
    } catch (e) {
      setStartError(e.message);
      setStarting(null);
    }
  };

  /** Start, Continue or View. Closed work has no button. */
  const actionButton = (item, className, label = item.action) => {
    if (item.action === "Start") {
      return (
        <button type="button" className={className} disabled={starting !== null} onClick={() => start(item.id)}>
          {starting === item.id ? "Starting..." : label}
        </button>
      );
    }
    return item.action ? (
      <Link className={className} to={quizPath(item.id)}>
        {label}
      </Link>
    ) : null;
  };

  const items = sortWorkItems((quizzes ?? []).map(quizToWorkItem));
  const shown = filterWorkItems(items, filter, search);
  const next = quizzes && nextOpenQuiz(quizzes);

  return (
    <div className="space-y-6 text-[#1B2654]">
      <input
        type="search"
        aria-label="Search quizzes"
        placeholder="Search quizzes"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        className="h-11 w-full max-w-[340px] rounded-[10px] border border-[#D5DEF5] bg-white px-4 text-sm outline-none focus:border-[#5069ef] focus:ring-2 focus:ring-[#5069ef]/20"
      />
      <div>
        <h1 className="text-[32px] font-bold leading-tight tracking-tight">Assessments</h1>
        <p className="mt-1.5 text-[15px] text-[#5F6B8C]">
          See what is due next, continue your work and check your marks.
        </p>
      </div>

      {listError && <Message>{listError}</Message>}
      {startError && <Message>{startError}</Message>}

      {next && (
        <section className="flex flex-wrap items-center justify-between gap-6 rounded-2xl bg-[#5069ef] px-7 py-[26px] text-white">
          <div className="min-w-0 space-y-1.5">
            <p className="text-sm font-semibold">Due {formatDue(next.deadline)}</p>
            <h2 className="break-words text-2xl font-bold">{next.title}</h2>
            <p className="text-sm">
              {next.courseName}. {next.questionCount} {next.questionCount === 1 ? "question" : "questions"},{" "}
              {next.timeLimitMinutes} {next.timeLimitMinutes === 1 ? "minute" : "minutes"}, {next.totalMarks} marks
            </p>
          </div>
          {actionButton(
            quizToWorkItem(next),
            `${BUTTON} bg-white text-[#3148C4]`,
            next.state === "IN_PROGRESS" ? "Continue quiz" : "Start quiz",
          )}
        </section>
      )}
      {quizzes && !next && (
        <section className="rounded-2xl bg-[#5069ef] px-7 py-[26px] text-white">
          <h2 className="text-2xl font-bold">You are all caught up</h2>
          <p className="mt-1.5 text-sm">There are no open quizzes right now.</p>
        </section>
      )}

      <div className="flex flex-wrap items-start gap-5">
        <section className="min-w-0 flex-[2_1_480px] space-y-3.5 rounded-2xl bg-white p-[22px]">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-lg font-bold">My work</h2>
            <div role="group" aria-label="Filter work" className="flex flex-wrap gap-1 rounded-xl bg-[#EEF3FF] p-1">
              {FILTERS.map(([value, label]) => (
                <button
                  key={value}
                  type="button"
                  aria-pressed={filter === value}
                  onClick={() => setFilter(value)}
                  className={`min-h-[44px] rounded-[9px] px-3.5 text-[13px] font-semibold ${
                    filter === value ? "bg-white text-[#3148C4]" : "text-[#4D5878]"
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          {!listError && !quizzes && <p className="text-sm text-[#5F6B8C]">Loading your work...</p>}
          {shown.map((item) => (
            <div key={item.key} className="flex flex-wrap items-center gap-x-4 gap-y-3 rounded-xl bg-[#F4F7FE] p-4">
              <div className="min-w-0 flex-[1_1_220px] space-y-1">
                <p className="break-words text-[15px] font-semibold">{item.title}</p>
                <p className="text-[13px] text-[#5F6B8C]">
                  {item.type} in {item.course}, {item.group === "closed" ? "closed" : "due"} {formatDue(item.dueAt)},{" "}
                  {item.marks}
                </p>
              </div>
              <span className={`rounded-lg px-2.5 py-1 text-[13px] font-semibold ${STATUS_STYLES[item.status]}`}>
                {item.status}
              </span>
              {actionButton(item, item.group === "todo" ? PRIMARY : LIGHT)}
            </div>
          ))}
          {quizzes && shown.length === 0 && (
            <p className="px-4 py-7 text-center text-sm text-[#5F6B8C]">
              {items.length === 0 ? "There are no quizzes yet." : "Nothing matches. Try another word or filter."}
            </p>
          )}
        </section>
        <div className="min-w-0 flex-[1_1_260px]">
          <TopicScoresCard scores={scores} error={scoresError} />
        </div>
      </div>
    </div>
  );
}
