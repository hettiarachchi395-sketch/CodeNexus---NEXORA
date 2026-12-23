import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Card } from "../../components/ui.jsx";
import Message from "../components/Message.jsx";
import QuestionNavigator from "../components/QuestionNavigator.jsx";
import QuizTimer from "../components/QuizTimer.jsx";
import { getAttempt, saveAnswer, submitAttempt } from "../studentApi.js";
import QuizResults from "./QuizResults.jsx";

const BUTTON = "min-h-[46px] rounded-[10px] px-5 text-sm font-semibold";

/** Loads the attempt, then shows either the running quiz or the results. */
export default function TakeQuiz({ quizId, onResult }) {
  const [attempt, setAttempt] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    getAttempt(quizId)
      .then((data) => active && setAttempt(data))
      .catch((e) => active && setError(e.message));
    return () => {
      active = false;
    };
  }, [quizId]);

  if (error || !attempt) {
    return (
      <div className="space-y-4">
        {error ? <Message>{error}</Message> : <p className="muted">Loading quiz...</p>}
        <Link className="btn-light" to="/student/quiz">
          Back to quizzes
        </Link>
      </div>
    );
  }
  if (attempt.status === "SUBMITTED") {
    return <QuizResults result={attempt.result} />;
  }

  const finished = (result) => {
    setAttempt({ ...attempt, status: "SUBMITTED", result });
    onResult({
      score: result.correctCount,
      percentage: result.percent,
      topics: Object.fromEntries(result.topics.map((t) => [t.name, t.percent])),
    });
  };
  return <RunningQuiz quizId={quizId} attempt={attempt} onFinished={finished} />;
}

function RunningQuiz({ quizId, attempt, onFinished }) {
  const { questions } = attempt;
  const [answers, setAnswers] = useState(() =>
    Object.fromEntries(
      questions.map((q) => [q.id, { selectedOption: q.selectedOption, markedForReview: q.markedForReview }]),
    ),
  );
  const [current, setCurrent] = useState(() =>
    Math.max(0, questions.findIndex((q) => q.selectedOption === null)),
  );
  const [pending, setPending] = useState(0);
  const [failed, setFailed] = useState([]); // ids of questions whose last save failed
  const [confirming, setConfirming] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [timeUp, setTimeUp] = useState(false);
  const [error, setError] = useState("");

  // The refs always hold the newest values, also inside the timer and the save queue.
  const latest = useRef(answers);
  const unsaved = useRef(new Set());
  const queue = useRef(Promise.resolve());

  /** Saves go one at a time, in order, so an older choice cannot overwrite a newer one. */
  const save = (questionId) => {
    setPending((n) => n + 1);
    queue.current = queue.current.then(async () => {
      try {
        await saveAnswer(quizId, questionId, latest.current[questionId]);
        unsaved.current.delete(questionId);
      } catch (e) {
        unsaved.current.add(questionId);
        setError(e.message);
      }
      setFailed([...unsaved.current]);
      setPending((n) => n - 1);
    });
    return queue.current;
  };

  const change = (questionId, changes) => {
    latest.current = { ...latest.current, [questionId]: { ...latest.current[questionId], ...changes } };
    setAnswers(latest.current);
    setConfirming(false);
    setError("");
    save(questionId);
  };

  const retry = () => {
    setError("");
    [...unsaved.current].forEach(save);
  };

  /** Waits for the saves first. After time is up, the server marks what it already has. */
  const submit = async (outOfTime) => {
    setSubmitting(true);
    setError("");
    await queue.current;
    if (!outOfTime && unsaved.current.size) {
      [...unsaved.current].forEach(save);
      await queue.current;
      if (unsaved.current.size) {
        setError("Some answers are not saved, so the quiz was not submitted. Try again.");
        setSubmitting(false);
        return;
      }
    }
    try {
      onFinished(await submitAttempt(quizId));
    } catch (e) {
      setError(e.message);
      setSubmitting(false);
    }
  };

  const question = questions[current];
  const answer = answers[question.id];
  const answered = questions.filter((q) => answers[q.id].selectedOption !== null).length;
  const unanswered = questions.length - answered;
  const locked = submitting || timeUp;
  const isLast = current === questions.length - 1;

  const go = (index) => {
    setCurrent(index);
    setConfirming(false);
  };
  const askToSubmit = () => {
    if (unanswered && !confirming) setConfirming(true);
    else submit(timeUp);
  };

  return (
    <div className="space-y-6 text-[#1B2654]">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="min-w-0">
          <h1 className="break-words text-[32px] font-bold leading-tight tracking-tight">{attempt.title}</h1>
          <p className="mt-1 text-[15px] text-[#5F6B8C]">{attempt.courseName}. Your answers save as you go.</p>
        </div>
        <QuizTimer
          seconds={attempt.remainingSeconds}
          onTimeUp={() => {
            setTimeUp(true);
            submit(true);
          }}
        />
      </div>

      {timeUp && <Message>Time is up. Your saved answers are being submitted.</Message>}
      {error && <Message>{error}</Message>}

      <div className="flex flex-wrap items-start gap-5">
        <Card className="min-w-0 flex-[2_1_480px] space-y-5">
          <div className="flex flex-wrap justify-between gap-2 text-sm text-[#5F6B8C]">
            <span>
              Question {current + 1} of {questions.length}
            </span>
            <span>
              Topic: {question.topic}, {question.marks} marks
            </span>
          </div>
          <h2 className="whitespace-pre-wrap break-words text-[21px] font-semibold leading-snug">
            {question.text}
          </h2>
          <div role="radiogroup" aria-label="Answers" className="space-y-2.5">
            {question.options.map((option, i) => {
              const on = answer.selectedOption === i;
              return (
                <button
                  key={i}
                  type="button"
                  role="radio"
                  aria-checked={on}
                  disabled={locked}
                  onClick={() => change(question.id, { selectedOption: i })}
                  className={
                    "flex min-h-[54px] w-full items-center gap-3.5 rounded-xl border-2 px-4 py-2.5 text-left text-[15px] font-medium " +
                    (on ? "border-[#4F67E8] bg-[#EEF2FF]" : "border-[#DCE4F8] bg-white")
                  }
                >
                  <span
                    className={
                      "grid h-[30px] w-[30px] flex-none place-items-center rounded-lg text-[13px] font-bold " +
                      (on ? "bg-[#4F67E8] text-white" : "bg-[#E9EFFD] text-[#3D4866]")
                    }
                  >
                    {"ABCD"[i]}
                  </span>
                  <span className="min-w-0 break-words">{option}</span>
                </button>
              );
            })}
          </div>
          <div className="flex flex-wrap justify-between gap-3">
            <button
              type="button"
              disabled={current === 0}
              onClick={() => go(current - 1)}
              className={`${BUTTON} bg-[#E3E9FD] text-[#3148C4]`}
            >
              Previous
            </button>
            <div className="flex flex-wrap gap-3">
              <button
                type="button"
                aria-pressed={answer.markedForReview}
                disabled={locked}
                onClick={() => change(question.id, { markedForReview: !answer.markedForReview })}
                className={`${BUTTON} ${
                  answer.markedForReview ? "bg-[#FFE2BC] text-[#7A4200]" : "bg-[#E3E9FD] text-[#3148C4]"
                }`}
              >
                {answer.markedForReview ? "Marked for review" : "Mark for review"}
              </button>
              <button
                type="button"
                disabled={isLast && locked}
                onClick={() => (isLast ? askToSubmit() : go(current + 1))}
                className={`${BUTTON} bg-[#4F67E8] text-white`}
              >
                {isLast ? "Finish quiz" : "Next question"}
              </button>
            </div>
          </div>
        </Card>

        <Card className="min-w-0 flex-[1_1_260px] space-y-4">
          <h2 className="text-lg font-bold">Your progress</h2>
          <QuestionNavigator questions={questions} answers={answers} current={current} onSelect={go} />
          <p className="text-sm text-[#5F6B8C]">
            {answered} of {questions.length} answered. Orange questions are marked for review.
          </p>
          <p role="status" className="text-sm font-semibold">
            {pending ? (
              <span className="text-[#5F6B8C]">Saving...</span>
            ) : failed.length ? (
              <span className="text-[#A81F3A]">
                Not saved.{" "}
                <button type="button" className="underline" disabled={locked} onClick={retry}>
                  Retry
                </button>
              </span>
            ) : (
              <span className="text-[#0F6B47]">All answers saved</span>
            )}
          </p>
          {confirming && (
            <p role="alert" className="rounded-[10px] bg-[#FFF0DC] p-3.5 text-sm text-[#7A4200]">
              {unanswered} not answered yet. Unanswered questions get 0 marks.
            </p>
          )}
          <button
            type="button"
            disabled={submitting}
            onClick={askToSubmit}
            className={`${BUTTON} w-full bg-[#1B2654] text-white`}
          >
            {submitting ? "Submitting..." : confirming ? "Submit anyway" : "Submit quiz"}
          </button>
        </Card>
      </div>
    </div>
  );
}
