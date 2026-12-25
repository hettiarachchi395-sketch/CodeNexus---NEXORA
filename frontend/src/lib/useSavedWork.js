// Connects a page to workSync: load when it opens, save shortly after a change.
import { useCallback, useEffect, useRef, useState } from "react";
import { classroomApi } from "./classroomApi.js";
import { createWorkSync } from "./workSync.js";

export function useSavedWork(kinds) {
  const latest = useRef(kinds);
  latest.current = kinds; // Always read the newest values of the page.
  const sync = useRef(null);
  const [status, setStatus] = useState({ state: "loading", message: "" });

  useEffect(() => {
    const names = Object.keys(latest.current);
    const current = createWorkSync({
      kinds: Object.fromEntries(
        names.map((kind) => [
          kind,
          {
            read: () => latest.current[kind].read(),
            apply: (work) => latest.current[kind].apply(work),
            merge: latest.current[kind].merge,
          },
        ]),
      ),
      api: classroomApi,
      storage: localStorage,
      onStatus: setStatus,
    });
    sync.current = current;
    current.load();

    const leave = () => current.flush(true);
    window.addEventListener("pagehide", leave);
    return () => {
      window.removeEventListener("pagehide", leave);
      current.flush();
      current.stop();
    };
  }, []);

  const touch = useCallback((kind) => sync.current?.touch(kind), []);
  return { status, touch };
}
