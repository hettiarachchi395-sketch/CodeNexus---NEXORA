import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { Card, Section } from "../../components/ui.jsx";
import GradeCard from "../components/GradeCard.jsx";
import Message from "../components/Message.jsx";
import ReviewWork from "../components/ReviewWork.jsx";
import WorkForm from "../components/WorkForm.jsx";
import { getAssignmentBrief, getMyMedia, saveDraft, submitWork } from "../submissionApi.js";
import { formatDue } from "../workItems.js";

const STEPS = ["Read the brief", "Add your work", "Review and submit"];
const MIN_EXPLANATION = 20;
const HAND_IN = [
  ["needsCode", "Code"],
  ["needsExplanation", "Written explanation"],
  ["needsMedia", "Photo or video"],
];

/** A new assignment id starts with a fresh page. */
export default function StudentAssignment() {
  const { id } = useParams();
  return <Submission key={id} id={id} />;
}

function Submission({ id }) {
  const [assignment, setAssignment] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [step, setStep] = useState(1);
  const [form, setForm] = useState({ code: "", explanation: "", file: null });
  const [own, setOwn] = useState(false);
  const [busy, setBusy] = useState("");
  const [error, setError] = useState("");
  const [saved, setSaved] = useState("");
  // Goes up after each save, so the preview downloads the newest file.
  const [fileVersion, setFileVersion] = useState(0);

  useEffect(() => {
    let active = true;
    getAssignmentBrief(id)
      .then((data) => {
        if (!active) return;
        setAssignment(data);
        setForm({ code: data.work?.code ?? "", explanation: data.work?.explanation ?? "", file: null });
      })
      .catch((e) => active && setLoadError(e.status === 400 || e.status === 404 ? "Assignment not found." : e.message));
    return () => {
      active = false;
    };
  }, [id]);

  const change = (changes) => {
    setForm((old) => ({ ...old, ...changes }));
    setSaved("");
    setError("");
    setOwn(false);
  };

  const go = (next) => {
    setStep(next);
    setError("");
    setSaved("");
    window.scrollTo(0, 0);
  };

  const send = async (action) => {
    setBusy(action);
    setError("");
    setSaved("");
    try {
      const data =
        action === "draft" ? await saveDraft(id, form) : await submitWork(id, { ...form, ownWork: own });
      setAssignment(data);
      // The file is now on the server, so it is not sent again.
      setForm({ code: data.work.code, explanation: data.work.explanation, file: null });
      setFileVersion((v) => v + 1);
      if (action === "draft") setSaved("Draft saved. Only you can see it until you submit.");
      else go(4);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy("");
    }
  };

  const back = (
    <Link className="btn-light" to="/student/assignments">
      Back to assignments
    </Link>
  );

  if (loadError) {
    return (
      <Section title="Assignment">
        <Message>{loadError}</Message>
        {back}
      </Section>
    );
  }
  if (!assignment) return <p className="muted">Loading assignment...</p>;

  const work = assignment.work;
  const submitted = work?.status === "SUBMITTED";
  const media = work?.media ?? null;
  const grade = work?.grade ?? null;
  const gradeWarning = grade && assignment.open && (
    <Message>If you replace your work, your marks are removed until it is graded again.</Message>
  );
  const checks = [
    assignment.needsCode && ["Code", form.code.trim() !== ""],
    assignment.needsExplanation && ["Explanation", form.explanation.trim().length >= MIN_EXPLANATION],
    assignment.needsMedia && ["Photo or video", Boolean(form.file || media)],
  ].filter(Boolean);
  const ready = checks.every(([, ok]) => ok);
  const preview = {
    asked: assignment,
    media,
    loadMedia: () => getMyMedia(id),
    mediaKey: form.file ? `${form.file.name}-${form.file.size}-${form.file.lastModified}` : `saved-${fileVersion}`,
  };

  return (
    <Section
      title={assignment.title}
      subtitle={`${assignment.courseName}, ${assignment.totalMarks} marks, due ${formatDue(assignment.deadline)}`}
    >
      {step < 4 && assignment.open && (
        <ol className="flex flex-wrap gap-2.5">
          {STEPS.map((label, index) => {
            const number = index + 1;
            const on = number === step;
            return (
              <li
                key={label}
                aria-current={on ? "step" : undefined}
                className={`flex items-center gap-2.5 rounded-xl py-2 pl-2 pr-4 text-sm font-semibold ${on ? "bg-white text-[#1B2654]" : "text-[#4D5878]"}`}
              >
                <span
                  className={`grid h-7 w-7 place-items-center rounded-lg ${
                    on ? "bg-[#4F67E8] text-white" : number < step ? "bg-[#DDF5E9] text-[#0F6B47]" : "bg-[#DCE4F8] text-[#3D4866]"
                  }`}
                >
                  {number}
                </span>
                {label}
              </li>
            );
          })}
        </ol>
      )}

      {step === 1 && (
        <div className="flex flex-wrap items-start gap-5">
          {grade && <GradeCard grade={grade} totalMarks={assignment.totalMarks} />}
          <Card className="min-w-0 flex-[2_1_480px] space-y-3.5">
            <p className="whitespace-pre-wrap break-words">{assignment.instructions}</p>
            {assignment.parts.map((part, index) => (
              <div key={index} className="flex justify-between gap-4 rounded-xl bg-[#F4F7FE] p-4">
                <div className="min-w-0">
                  <h3 className="break-words text-[15px] font-semibold">{part.name}</h3>
                  <p className="break-words text-sm text-[#4D5878]">{part.description}</p>
                </div>
                <span className="flex-none text-sm font-semibold text-[#3148C4]">{part.marks} marks</span>
              </div>
            ))}
          </Card>
          <Card className="flex min-w-0 flex-[1_1_260px] flex-col gap-3.5">
            <h2 className="text-lg font-bold">What to hand in</h2>
            <ul className="list-disc pl-5 text-sm leading-loose text-[#3D4866]">
              {HAND_IN.filter(([field]) => assignment[field]).map(([field, label]) => (
                <li key={field}>{label}</li>
              ))}
            </ul>
            {submitted && <Message type="good">Submitted {formatDue(work.submittedAt)}.</Message>}
            {!assignment.open && <Message>The deadline has passed, so work can no longer change.</Message>}
            {work?.regrading && <Message>Your new work is waiting to be graded.</Message>}
            {gradeWarning}
            {assignment.open && (
              <button type="button" className="btn" onClick={() => go(2)}>
                {submitted ? "Replace my work" : work ? "Continue submission" : "Start submission"}
              </button>
            )}
            {back}
          </Card>
          {work && (submitted || !assignment.open) && (
            <Card className="min-w-0 flex-[1_1_100%] space-y-4">
              <h2 className="text-lg font-bold">{submitted ? "Your submitted work" : "Your draft (not submitted)"}</h2>
              <ReviewWork {...preview} code={work.code} explanation={work.explanation} />
            </Card>
          )}
        </div>
      )}

      {step === 2 && (
        <div className="flex flex-wrap items-start gap-5">
          <Card className="min-w-0 flex-[2_1_480px]">
            <fieldset disabled={busy !== ""} className="min-w-0">
              <WorkForm {...preview} code={form.code} explanation={form.explanation} file={form.file} onChange={change} />
            </fieldset>
          </Card>
          <Card className="flex min-w-0 flex-[1_1_260px] flex-col gap-3.5">
            <h2 className="text-lg font-bold">Checklist</h2>
            {checks.map(([label, ok]) => (
              <div key={label} className="flex justify-between gap-3 text-sm">
                <span>{label}</span>
                <span className={`font-semibold ${ok ? "text-[#0F6B47]" : "text-[#8A4B00]"}`}>
                  {ok ? "Added" : "Needed"}
                </span>
              </div>
            ))}
            <p role="status" className="text-[13px] text-[#5F6B8C]">
              {ready
                ? "Everything is ready."
                : `Add everything on this list to continue.${assignment.needsExplanation ? ` The explanation needs at least ${MIN_EXPLANATION} characters.` : ""}`}
            </p>
            {submitted && (
              <p className="text-[13px] text-[#5F6B8C]">Your earlier submission stays until you submit again.</p>
            )}
            {gradeWarning}
            {error && <Message>{error}</Message>}
            {saved && <Message type="good">{saved}</Message>}
            <button type="button" className="btn" disabled={!ready || busy !== ""} onClick={() => go(3)}>
              Review submission
            </button>
            {!submitted && (
              <button type="button" className="btn-light" disabled={busy !== ""} onClick={() => send("draft")}>
                {busy === "draft" ? "Saving..." : "Save draft"}
              </button>
            )}
            <button type="button" className="btn-light" disabled={busy !== ""} onClick={() => go(1)}>
              Back to brief
            </button>
          </Card>
        </div>
      )}

      {step === 3 && (
        <Card className="max-w-[760px] space-y-4">
          <h2 className="text-xl font-bold">Check your work before you send it</h2>
          <ReviewWork {...preview} code={form.code} explanation={form.explanation} file={form.file} />
          <label className="flex min-h-[44px] items-center gap-3 text-[15px]">
            <input
              type="checkbox"
              className="h-5 w-5 accent-[#4F67E8]"
              checked={own}
              onChange={(e) => setOwn(e.target.checked)}
            />
            This is my own work.
          </label>
          {gradeWarning}
          {error && <Message>{error}</Message>}
          <div className="flex flex-wrap gap-3">
            <button type="button" className="btn-light" disabled={busy !== ""} onClick={() => go(2)}>
              Edit
            </button>
            <button type="button" className="btn" disabled={!own || busy !== ""} onClick={() => send("submit")}>
              {busy === "submit" ? "Submitting..." : "Submit assignment"}
            </button>
          </div>
        </Card>
      )}

      {step === 4 && (
        <Card className="max-w-[760px] space-y-3.5">
          <h2 className="text-2xl font-bold">Assignment submitted</h2>
          <p className="text-[15px] text-[#4D5878]">You can replace your work until the deadline.</p>
          <div className="flex flex-wrap gap-3">
            <Link className="btn" to="/student/assessments">
              Back to assessments
            </Link>
            <button
              type="button"
              className="btn-light"
              onClick={() => {
                setOwn(false);
                go(2);
              }}
            >
              Replace my work
            </button>
            <button type="button" className="btn-light" onClick={() => go(1)}>
              See what I sent
            </button>
          </div>
        </Card>
      )}
    </Section>
  );
}
