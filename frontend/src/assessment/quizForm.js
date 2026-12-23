// Turns server data into form values and back again.

export const emptyQuestion = () => ({
  text: "",
  topicId: "",
  marks: "",
  options: ["", "", "", ""],
  correctOption: null,
});

export const emptyQuiz = () => ({
  id: null,
  version: null,
  status: "DRAFT",
  title: "",
  courseId: "",
  timeLimitMinutes: "",
  deadline: "",
  questions: [emptyQuestion()],
});

const numberOrNull = (value) => (value === "" ? null : Number(value));

// UTC time from the server -> the local time a datetime-local input needs.
export function toLocalInput(iso) {
  if (!iso) return "";
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16);
}

export const toForm = (quiz) => ({
  id: quiz.id,
  version: quiz.version,
  status: quiz.status,
  title: quiz.title,
  courseId: quiz.courseId,
  timeLimitMinutes: String(quiz.timeLimitMinutes ?? ""),
  deadline: toLocalInput(quiz.deadline),
  questions: quiz.questions.length
    ? quiz.questions.map((q) => ({
        text: q.text,
        topicId: String(q.topicId ?? ""),
        marks: String(q.marks ?? ""),
        options: q.options,
        correctOption: q.correctOption,
      }))
    : [emptyQuestion()],
});

export const toRequest = (form) => ({
  version: form.version,
  title: form.title,
  courseId: form.courseId,
  timeLimitMinutes: numberOrNull(form.timeLimitMinutes),
  deadline: form.deadline ? new Date(form.deadline).toISOString() : null,
  questions: form.questions.map((q) => ({
    text: q.text,
    topicId: numberOrNull(q.topicId),
    marks: numberOrNull(q.marks),
    options: q.options,
    correctOption: q.correctOption,
  })),
});

export const onlyDigits = (value) => value.replace(/\D/g, "").slice(0, 4);
