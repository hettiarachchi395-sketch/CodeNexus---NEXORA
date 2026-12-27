import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Message from "../components/Message.jsx";
import TopicScoresCard from "../components/TopicScoresCard.jsx";
import { getQuizzes, getTopicScores, startAttempt } from "../studentApi.js";
import { getAssignments } from "../submissionApi.js";
import {
  FILTERS,
  assignmentToWorkItem,
  filterWorkItems,
  formatDue,
  nextOpenItem,
  quizToWorkItem,
  sortWorkItems,
} from "../workItems.js";

const STATUS_STYLES = {
  "To do": "bg-[#FFF0DC] text-[#8A4B00]",
  "In progress": "bg-[#FFE2BC] text-[#7A4200]",
  "Draft saved": "bg-[#FFE2BC] text-[#7A4200]",
  Submitted: "bg-[#E3E9FD] text-[#3148C4]",
  Graded: "bg-[#DDF5E9] text-[#0F6B47]",
  Closed: "bg-[#FCE8EC] text-[#A81F3A]",
};

const BUTTON =
  "inline-flex min-h-[44px] min-w-[96px] items-center justify-center rounded-[10px] px-4 text-sm font-semibold disabled:opacity-60";
const PRIMARY = `${BUTTON} bg-[#5069ef] text-white`;
const LIGHT = `${BUTTON} bg-[#E3E9FD] text-[#3148C4]`;

export default function AssessmentDashboard() {
  const navigate = useNavigate();
  const [quizzes, setQuizzes] = useState(null);
  const [assignments, setAssignments] = useState(null);
  const [assignmentError, setAssignmentError] = useState("");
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
    getAssignments()
      .then((rows) => active && setAssignments(rows))
      .catch((e) => active && setAssignmentError(e.message));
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
      navigate(`/student/quiz?quiz=${id}`);
    } catch (e) {
      setStartError(e.message);
      setStarting(null);
    }
  };

  /** Start, Continue or View. A closed quiz has no button. Only starting a quiz needs a server call. */
  const actionButton = (item, className, label = item.action) => {
    if (item.type === "Quiz" && item.action === "Start") {
      return (
        <button type="button" className={className} disabled={starting !== null} onClick={() => start(item.id)}>
          {starting === item.id ? "Starting..." : label}
        </button>
      );
    }
    return item.action ? (
      <Link className={className} to={item.path}>
        {label}
      </Link>
    ) : null;
  };

  const items = sortWorkItems([
    ...(quizzes ?? []).map(quizToWorkItem),
    ...(assignments ?? []).map(assignmentToWorkItem),
  ]);
  const shown = filterWorkItems(items, filter, search);
  // Wait for both lists, so "due next" does not jump from one to the other.
  const loaded = (quizzes !== null || listError !== "") && (assignments !== null || assignmentError !== "");
  const complete = quizzes !== null && assignments !== null;
  const next = loaded ? nextOpenItem(items) : null;

  return (
    <div className="space-y-6 text-[#1B2654]">
      <input
        type="search"
        aria-label="Search your work"
        placeholder="Search your work"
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
      {assignmentError && assignmentError !== listError && <Message>{assignmentError}</Message>}
      {startError && <Message>{startError}</Message>}

      {next && (
        <section className="flex flex-wrap items-center justify-between gap-6 rounded-2xl bg-[#5069ef] px-7 py-[26px] text-white">
          <div className="min-w-0 space-y-1.5">
            <p className="text-sm font-semibold">Due {formatDue(next.dueAt)}</p>
            <h2 className="break-words text-2xl font-bold">{next.title}</h2>
            <p className="text-sm">{next.details}</p>
          </div>
          {actionButton(next, `${BUTTON} bg-white text-[#3148C4]`, `${next.action} ${next.type.toLowerCase()}`)}
        </section>
      )}
      {complete && !next && (
        <section className="rounded-2xl bg-[#5069ef] px-7 py-[26px] text-white">
          <h2 className="text-2xl font-bold">You are all caught up</h2>
          <p className="mt-1.5 text-sm">There is no open work right now.</p>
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

          {!loaded && <p className="text-sm text-[#5F6B8C]">Loading your work...</p>}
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
          {complete && shown.length === 0 && (
            <p className="px-4 py-7 text-center text-sm text-[#5F6B8C]">
              {items.length === 0 ? "There is no work yet." : "Nothing matches. Try another word or filter."}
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
