const API = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "") + "/assessment/student";

// DEMO ONLY: replace this header with the real login token when login is ready.
const DEMO_HEADERS = { "X-Demo-User": "student" };

/** Errors carry the HTTP status (0 when the server could not be reached). */
async function request(path, method = "GET", body) {
  const failure = (message, status) => Object.assign(new Error(message), { status });
  let response;
  try {
    response = await fetch(API + path, {
      method,
      headers: { "Content-Type": "application/json", ...DEMO_HEADERS },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: AbortSignal.timeout(10000),
    });
  } catch {
    throw failure("Cannot reach the server. Check your connection and try again.", 0);
  }
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw failure(
      typeof data?.error === "string" && response.status < 500
        ? data.error
        : "The server had a problem. Please try again.",
      response.status,
    );
  }
  return data;
}

const attemptPath = (quizId) => `/quizzes/${encodeURIComponent(quizId)}/attempt`;

export const getQuizzes = () => request("/quizzes");
export const getTopicScores = () => request("/topic-scores");
export const startAttempt = (quizId) => request(attemptPath(quizId), "POST");
export const getAttempt = (quizId) => request(attemptPath(quizId));
export const saveAnswer = (quizId, questionId, answer) =>
  request(`${attemptPath(quizId)}/answers/${questionId}`, "PUT", answer);
export const submitAttempt = (quizId) => request(`${attemptPath(quizId)}/submit`, "POST");
