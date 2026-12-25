// Keeps the browser copy and the server copy of a page's work the same.
// No React and no fetch here, so it can be tested on its own.

// Saves of one kind go one after another, also after the page was left and opened again.
const queues = {};

const flagKey = (kind) => `nexora-classroom-pending-${kind}`;

/** Finished tasks from both copies are kept. */
export function joinTasks(mine, theirs) {
  return { done: [...new Set([...theirs.done, ...mine.done])] };
}

/**
 * kinds: { python: { read, apply, merge? }, ... }
 *   read() gives the browser copy, apply(work) puts another copy on the page.
 * api: { load(), save(kind, work, leaving) }
 * storage: localStorage. It remembers which changes have not reached the server.
 */
export function createWorkSync({ kinds, api, storage, onStatus, delay = 1000 }) {
  const names = Object.keys(kinds);
  const timers = {};
  const problems = {}; // kind -> why it could not be saved
  const touched = new Set(); // Changed while we were loading.
  let loaded = false;
  let loading = null;
  let stopped = false;
  let changes = 0;

  const flag = (kind) => storage.getItem(flagKey(kind));
  const mark = (kind) => storage.setItem(flagKey(kind), `${Date.now()}-${++changes}-${Math.random()}`);

  const report = () => {
    if (stopped) return;
    const failed = Object.values(problems);
    if (failed.length) onStatus({ state: "local", message: failed.find(Boolean) || "" });
    else if (!loaded) onStatus({ state: "loading", message: "" });
    else onStatus({ state: names.some(flag) ? "saving" : "saved", message: "" });
  };

  const send = (kind, leaving) => {
    queues[kind] = (queues[kind] || Promise.resolve()).then(async () => {
      const change = flag(kind);
      try {
        // No flag means there is nothing left to send.
        if (change) await api.save(kind, kinds[kind].read(), leaving);
        // A newer change may have been made while this one was being sent.
        if (flag(kind) === change) storage.removeItem(flagKey(kind));
        delete problems[kind];
      } catch (error) {
        problems[kind] = error.message;
      }
      report();
    });
    return queues[kind];
  };

  const loadNow = async () => {
    await Promise.all(names.map((kind) => queues[kind]));
    touched.clear();
    let server;
    try {
      server = await api.load();
    } catch (error) {
      names.forEach((kind) => (problems[kind] = error.message));
      report();
      return;
    }
    loaded = true;

    const sends = names.map((kind) => {
      delete problems[kind];
      const { read, apply, merge } = kinds[kind];
      const mine = read();
      const theirs = server[kind];
      // Changes that never reached the server win over the server copy.
      const unsent = Boolean(flag(kind)) || touched.has(kind);

      let result = mine;
      if (theirs && merge) result = merge(mine, theirs);
      else if (theirs && !unsent) result = theirs;

      const differs = JSON.stringify(result) !== JSON.stringify(mine);
      // Also after the page was left: what we send below must include this.
      if (differs) apply(result);
      if (!theirs || JSON.stringify(result) !== JSON.stringify(theirs)) {
        if (!flag(kind)) mark(kind);
      } else {
        storage.removeItem(flagKey(kind)); // Both copies are already the same.
      }
      return send(kind);
    });
    report();
    await Promise.all(sends);
  };

  const load = () => {
    loading ||= loadNow().finally(() => (loading = null));
    return loading;
  };

  // Sends everything that is waiting. If loading failed before, load first,
  // so that we never save without having seen the server copy.
  const saveWaiting = async (leaving) => {
    if (loading) await loading;
    if (!loaded) await load();
    else await Promise.all(names.map((kind) => send(kind, leaving)));
  };

  const clearTimers = () => {
    const waiting = Object.keys(timers);
    waiting.forEach((kind) => {
      clearTimeout(timers[kind]);
      delete timers[kind];
    });
    return waiting.length > 0;
  };

  return {
    load,
    /** Call after the student changes something. */
    touch(kind) {
      mark(kind);
      touched.add(kind);
      clearTimeout(timers[kind]);
      timers[kind] = setTimeout(() => {
        delete timers[kind];
        saveWaiting();
      }, delay);
      report();
    },
    /** Saves now instead of after the delay. Used when the page is left. */
    flush(leaving) {
      return clearTimers() ? saveWaiting(leaving) : Promise.resolve();
    },
    stop() {
      stopped = true;
    },
  };
}
