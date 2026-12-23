// Turns server data into assignment form values and back again.
import { toLocalInput } from "./quizForm.js";

export const emptyPart = () => ({ name: "", description: "", marks: "" });

export const emptyAssignment = () => ({
  id: null,
  version: null,
  status: "DRAFT",
  title: "",
  courseId: "",
  instructions: "",
  deadline: "",
  needsCode: false,
  codeLanguage: "",
  needsExplanation: false,
  needsMedia: false,
  parts: [emptyPart()],
});

export const toForm = (assignment) => ({
  id: assignment.id,
  version: assignment.version,
  status: assignment.status,
  title: assignment.title,
  courseId: assignment.courseId,
  instructions: assignment.instructions,
  deadline: toLocalInput(assignment.deadline),
  needsCode: assignment.needsCode,
  codeLanguage: assignment.codeLanguage ?? "",
  needsExplanation: assignment.needsExplanation,
  needsMedia: assignment.needsMedia,
  parts: assignment.parts.map((p) => ({
    name: p.name,
    description: p.description,
    marks: String(p.marks ?? ""),
  })),
});

// A part with nothing typed in it is left out, so an untouched form can be saved.
const isBlank = (part) => !part.name.trim() && !part.description.trim() && part.marks === "";

export const toRequest = (form) => ({
  version: form.version,
  title: form.title,
  courseId: form.courseId,
  instructions: form.instructions,
  deadline: form.deadline ? new Date(form.deadline).toISOString() : null,
  needsCode: form.needsCode,
  codeLanguage: form.needsCode && form.codeLanguage ? form.codeLanguage : null,
  needsExplanation: form.needsExplanation,
  needsMedia: form.needsMedia,
  parts: form.parts
    .filter((p) => !isBlank(p))
    .map((p) => ({
      name: p.name,
      description: p.description,
      marks: p.marks === "" ? null : Number(p.marks),
    })),
});
