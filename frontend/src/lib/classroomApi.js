// Talks to the classroom addresses of the backend.
const API = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "") + "/classroom/work";

// Browsers only let a small request finish after the tab is closed.
const KEEPALIVE_LIMIT = 60000;

async function request(path, options) {
  let response;
  try {
    response = await fetch(API + path, { ...options, signal: AbortSignal.timeout(8000) });
  } catch {
    throw new Error(""); // The backend is off or too slow.
  }
  if (!response.ok) {
    const data = await response.json().catch(() => null);
    // Show the server's reason only when the request itself was the problem.
    throw new Error(response.status < 500 && typeof data?.error === "string" ? data.error : "");
  }
  return response.status === 204 ? null : response.json().catch(() => Promise.reject(new Error("")));
}

export const classroomApi = {
  load: () => request("", {}),
  save: (kind, work, leaving) => {
    const body = JSON.stringify(work);
    return request(`/${kind}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body,
      keepalive: Boolean(leaving) && body.length < KEEPALIVE_LIMIT,
    });
  },
};
