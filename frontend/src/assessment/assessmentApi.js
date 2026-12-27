const API = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "") + "/assessment/instructor";

// DEMO ONLY: replace this header with the real login token when login is ready.
const DEMO_HEADERS = { "X-Demo-User": "instructor" };

async function request(path, method = "GET", body) {
  let response;
  try {
    response = await fetch(API + path, {
      method,
      headers: { "Content-Type": "application/json", ...DEMO_HEADERS },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new Error("Cannot reach the server. Check that the backend is running.");
  }
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const message =
      typeof data?.error === "string" && response.status < 500
        ? data.error
        : "The server had a problem. Check that the backend is running.";
    throw Object.assign(new Error(message), { status: response.status });
  }
  return data;
}

export const getCourses = () => request("/courses");
export const getMyQuizzes = () => request("/quizzes");
export const getQuiz = (id) => request(`/quizzes/${encodeURIComponent(id)}`);
export const createQuiz = (quiz) => request("/quizzes", "POST", quiz);
export const updateQuiz = (id, quiz) => request(`/quizzes/${id}`, "PUT", quiz);
export const publishQuiz = (id) => request(`/quizzes/${id}/publish`, "POST");

export const getMyAssignments = () => request("/assignments");
export const getAssignment = (id) => request(`/assignments/${encodeURIComponent(id)}`);
export const createAssignment = (assignment) => request("/assignments", "POST", assignment);
export const updateAssignment = (id, assignment) => request(`/assignments/${id}`, "PUT", assignment);
export const publishAssignment = (id) => request(`/assignments/${id}/publish`, "POST");
export const saveGrade = (id, submissionId, grade) =>
  request(`/assignments/${encodeURIComponent(id)}/submissions/${submissionId}/grade`, "PUT", grade);
