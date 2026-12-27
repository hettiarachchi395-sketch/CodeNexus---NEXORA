// Talks to the live classroom addresses of the backend.
import { demoHeaders } from "./demoUser.js";

const API = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "") + "/classroom";

export const OFFLINE_MESSAGE =
  "The classroom server is not answering. Check that the backend is running.";

/** Errors carry the HTTP status, or 0 when the server could not be reached. */
async function request(path, method = "GET", leaving = false) {
  const failure = (message, status) => Object.assign(new Error(message), { status });
  let response;
  try {
    response = await fetch(API + path, {
      method,
      headers: demoHeaders(),
      signal: AbortSignal.timeout(8000),
      // Lets the leave time be sent while the tab is closing.
      keepalive: leaving,
    });
  } catch {
    throw failure(OFFLINE_MESSAGE, 0);
  }
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  // The development server answers 500 or 502 when the backend is off.
  if (response.status >= 500 || (response.ok && data === null)) throw failure(OFFLINE_MESSAGE, 0);
  if (!response.ok) throw failure(data?.error || "Something went wrong.", response.status);
  return data;
}

const classPath = (id) => `/classes/${encodeURIComponent(id)}`;

export const liveApi = {
  me: () => request("/me"),
  demoUsers: () => request("/demo-users"),
  schedule: () => request("/classes"),
  join: (id) => request(`${classPath(id)}/join`, "POST"),
  ping: (id) => request(`${classPath(id)}/ping`, "POST"),
  leave: (id) => request(`${classPath(id)}/leave`, "POST", true),
};
