// Calls for handing in assignments. Saving and submitting upload a form, so they get a longer time limit.
const API = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "") + "/assessment";

// DEMO ONLY: replace these headers with the real login when it is ready.
const STUDENT = { "X-Demo-User": "student" };
const INSTRUCTOR = { "X-Demo-User": "instructor" };

export const MAX_MEDIA_BYTES = 20 * 1024 * 1024;
export const MEDIA_ACCEPT = ".jpg,.jpeg,.png,.webp,.mp4,.mov,.webm";

/** Errors carry the HTTP status (0 when the server could not be reached). */
async function request(path, { headers = STUDENT, body, asFile = false } = {}) {
  const failure = (message, status) => Object.assign(new Error(message), { status });
  let response;
  try {
    // No Content-Type here: the browser sets it for a form upload.
    response = await fetch(API + path, {
      method: body ? "POST" : "GET",
      headers,
      body,
      signal: AbortSignal.timeout(120000),
    });
  } catch {
    throw failure("Cannot reach the server. Check your connection and try again.", 0);
  }
  if (response.ok && asFile) return response.blob();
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

const mine = (id) => `/student/assignments/${encodeURIComponent(id)}`;
const submissions = (id) => `/instructor/assignments/${encodeURIComponent(id)}/submissions`;

const toForm = ({ code, explanation, file, ownWork }) => {
  const form = new FormData();
  form.append("code", code);
  form.append("explanation", explanation);
  if (file) form.append("media", file);
  if (ownWork) form.append("ownWork", "true");
  return form;
};

export const getAssignments = () => request("/student/assignments");
export const getAssignmentBrief = (id) => request(mine(id));
export const saveDraft = (id, work) => request(`${mine(id)}/draft`, { body: toForm(work) });
export const submitWork = (id, work) => request(`${mine(id)}/submit`, { body: toForm(work) });
export const getMyMedia = (id) => request(`${mine(id)}/media`, { asFile: true });

export const getSubmissions = (id) => request(submissions(id), { headers: INSTRUCTOR });
export const getSubmission = (id, submissionId) =>
  request(`${submissions(id)}/${submissionId}`, { headers: INSTRUCTOR });
export const getSubmissionMedia = (id, submissionId) =>
  request(`${submissions(id)}/${submissionId}/media`, { headers: INSTRUCTOR, asFile: true });
