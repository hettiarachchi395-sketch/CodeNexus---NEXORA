// DEMO ONLY: remembers which demo user this browser tab chose. The list of users
// is in the backend (DemoClassroomUserProvider). Real login will replace this file.
const KEY = "nexora-demo-classroom-user";

// A link like /?demo=student2 also chooses. Read it now, before any redirect drops it.
const fromLink = new URLSearchParams(window.location.search).get("demo");
if (fromLink) sessionStorage.setItem(KEY, fromLink);

export const chooseDemoUser = (key) => sessionStorage.setItem(KEY, key);
export const clearDemoUser = () => sessionStorage.removeItem(KEY);

export function demoHeaders() {
  const key = sessionStorage.getItem(KEY);
  return key ? { "X-Demo-User": key } : {};
}

export const isDemoChoice = () => sessionStorage.getItem(KEY) !== null;
