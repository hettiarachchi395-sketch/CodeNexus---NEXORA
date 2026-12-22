import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Section } from "../../components/ui.jsx";
import { createQuiz, getCourses, getQuiz, publishQuiz, updateQuiz } from "../assessmentApi.js";
import Message from "../components/Message.jsx";
import QuestionEditor from "../components/QuestionEditor.jsx";
import QuestionList from "../components/QuestionList.jsx";
import QuizDetailsForm from "../components/QuizDetailsForm.jsx";
import { emptyQuestion, emptyQuiz, toForm, toRequest } from "../quizForm.js";

export default function QuizBuilder() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [courses, setCourses] = useState([]);
  const [quiz, setQuiz] = useState(null);
  const [selected, setSelected] = useState(0);
  const [message, setMessage] = useState(null);
  const [busy, setBusy] = useState(false);
  // The quiz already on screen, so the first save does not load it again.
  const shownId = useRef(null);

  useEffect(() => {
    if (id && shownId.current === id) return undefined;
    let active = true;
    shownId.current = null;
    setQuiz(null);
    setSelected(0);
    setMessage(null);
    Promise.all([getCourses(), id ? getQuiz(id) : null])
      .then(([courseList, saved]) => {
        if (!active) return;
        shownId.current = id ?? null;
        setCourses(courseList);
        setQuiz(saved ? toForm(saved) : emptyQuiz());
      })
      .catch((e) => active && setMessage({ type: "warning", text: e.message }));
    return () => {
      active = false;
    };
  }, [id]);

  if (!quiz) {
    return (
      <Section title={id ? "Edit quiz" : "Create a quiz"}>
        {message ? (
          <Message type={message.type}>{message.text}</Message>
        ) : (
          <p className="muted">Loading quiz...</p>
        )}
      </Section>
    );
  }

  const published = quiz.status === "PUBLISHED";
  const topics = courses.find((c) => c.id === quiz.courseId)?.topics ?? [];

  const change = (part) => {
    setMessage(null);
    setQuiz((q) => ({ ...q, ...part }));
  };

  const changeQuestion = (part) =>
    change({ questions: quiz.questions.map((q, i) => (i === selected ? { ...q, ...part } : q)) });

  // Topics belong to one course, so they are cleared when the course changes.
  const changeCourse = (courseId) =>
    change({ courseId, questions: quiz.questions.map((q) => ({ ...q, topicId: "" })) });

  const addQuestion = () => {
    change({ questions: [...quiz.questions, emptyQuestion()] });
    setSelected(quiz.questions.length);
  };

  const deleteQuestion = () => {
    change({ questions: quiz.questions.filter((_, i) => i !== selected) });
    setSelected(Math.max(0, selected - 1));
  };

  const save = async () => {
    const request = toRequest(quiz);
    const saved = quiz.id ? await updateQuiz(quiz.id, request) : await createQuiz(request);
    setQuiz(toForm(saved));
    if (!quiz.id) {
      shownId.current = String(saved.id);
      navigate(`/instructor/quizzes/${saved.id}`, { replace: true });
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
      setQuiz(toForm(await publishQuiz(saved.id)));
    }, "Quiz published. It is now locked.");

  return (
    <Section
      title={published ? "View quiz" : quiz.id ? "Edit quiz" : "Create a quiz"}
      subtitle={
        published
          ? "This quiz is published, so it cannot change."
          : "Give every question a topic, so students get the right revision videos."
      }
      action={
        !published && (
          <div className="flex flex-wrap gap-3">
            <button type="button" className="btn-light" disabled={busy} onClick={saveDraft}>
              Save draft
            </button>
            <button type="button" className="btn" disabled={busy} onClick={publish}>
              Publish quiz
            </button>
          </div>
        )
      }
    >
      {message && <Message type={message.type}>{message.text}</Message>}
      <fieldset disabled={busy || published} className="min-w-0">
        <QuizDetailsForm
          quiz={quiz}
          courses={courses}
          onChange={change}
          onCourseChange={changeCourse}
        />
      </fieldset>
      <div className="flex flex-wrap items-start gap-5">
        <QuestionList
          questions={quiz.questions}
          topics={topics}
          selected={selected}
          readOnly={busy || published}
          onSelect={setSelected}
          onAdd={addQuestion}
        />
        <QuestionEditor
          number={selected + 1}
          question={quiz.questions[selected]}
          topics={topics}
          readOnly={busy || published}
          canDelete={quiz.questions.length > 1}
          onChange={changeQuestion}
          onDelete={deleteQuestion}
        />
      </div>
    </Section>
  );
}
