import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Section } from "../../components/ui.jsx";
import {
  createAssignment,
  getAssignment,
  getCourses,
  publishAssignment,
  updateAssignment,
} from "../assessmentApi.js";
import { emptyAssignment, emptyPart, toForm, toRequest } from "../assignmentForm.js";
import AssignmentDetailsForm from "../components/AssignmentDetailsForm.jsx";
import HandInChoices from "../components/HandInChoices.jsx";
import MarkingParts from "../components/MarkingParts.jsx";
import Message from "../components/Message.jsx";

// The form always shows at least one part box.
const toScreen = (saved) => {
  const form = toForm(saved);
  return form.parts.length || form.status === "PUBLISHED" ? form : { ...form, parts: [emptyPart()] };
};

export default function AssignmentBuilder() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [courses, setCourses] = useState([]);
  const [assignment, setAssignment] = useState(null);
  const [message, setMessage] = useState(null);
  const [busy, setBusy] = useState(false);
  // The assignment already on screen, so the first save does not load it again.
  const shownId = useRef(null);

  useEffect(() => {
    if (id && shownId.current === id) return undefined;
    let active = true;
    shownId.current = null;
    setAssignment(null);
    setMessage(null);
    Promise.all([getCourses(), id ? getAssignment(id) : null])
      .then(([courseList, saved]) => {
        if (!active) return;
        shownId.current = id ?? null;
        setCourses(courseList);
        setAssignment(saved ? toScreen(saved) : emptyAssignment());
      })
      .catch((e) => active && setMessage({ type: "warning", text: e.message }));
    return () => {
      active = false;
    };
  }, [id]);

  if (!assignment) {
    return (
      <Section title={id ? "Edit assignment" : "Create an assignment"}>
        {message ? (
          <Message type={message.type}>{message.text}</Message>
        ) : (
          <p className="muted">Loading assignment...</p>
        )}
      </Section>
    );
  }

  const published = assignment.status === "PUBLISHED";

  const change = (part) => {
    setMessage(null);
    setAssignment((a) => ({ ...a, ...part }));
  };

  const save = async () => {
    const request = toRequest(assignment);
    const saved = assignment.id
      ? await updateAssignment(assignment.id, request)
      : await createAssignment(request);
    setAssignment(toScreen(saved));
    if (!assignment.id) {
      shownId.current = String(saved.id);
      navigate(`/instructor/assignments/${saved.id}`, { replace: true });
    }
    return saved;
  };

  const run = async (action, successText) => {
    setBusy(true);
    setMessage(null);
    try {
      await action();
      setMessage({ type: "good", text: successText });
    } catch (e) {
      setMessage({ type: "warning", text: e.message });
    } finally {
      setBusy(false);
    }
  };

  const saveDraft = () => run(save, "Draft saved.");

  const publish = () =>
    run(async () => {
      const saved = await save();
      setAssignment(toScreen(await publishAssignment(saved.id)));
    }, "Assignment published. It is now locked.");

  return (
    <Section
      title={published ? "View assignment" : assignment.id ? "Edit assignment" : "Create an assignment"}
      subtitle={
        published
          ? "This assignment is published, so it cannot change."
          : "Say what to do, how it is marked and what students hand in."
      }
      action={
        !published && (
          <div className="flex flex-wrap gap-3">
            <button type="button" className="btn-light" disabled={busy} onClick={saveDraft}>
              Save draft
            </button>
            <button type="button" className="btn" disabled={busy} onClick={publish}>
              Publish assignment
            </button>
          </div>
        )
      }
    >
      {message && <Message type={message.type}>{message.text}</Message>}
      <fieldset disabled={busy || published} className="min-w-0">
        <AssignmentDetailsForm assignment={assignment} courses={courses} onChange={change} />
      </fieldset>
      <div className="flex flex-wrap items-start gap-5">
        <MarkingParts
          parts={assignment.parts}
          readOnly={busy || published}
          onChange={(parts) => change({ parts })}
        />
        <HandInChoices assignment={assignment} readOnly={busy || published} onChange={change} />
      </div>
    </Section>
  );
}
