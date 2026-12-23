// The page uses this file to talk to pythonWorker.js.
const TIME_LIMIT = 5000;
const LOAD_LIMIT = 180000; // The first load is about 12 MB, so slow internet needs time.

let worker = null;
let ready = null;
let lastRun = Promise.resolve();

function removeWorker() {
  worker?.terminate();
  worker = null;
  ready = null;
}

// Starts Python once. Calling it again returns the same promise.
export function loadPython() {
  if (ready) return ready;

  ready = new Promise((resolve, reject) => {
    const fail = () => {
      clearTimeout(timer);
      removeWorker(); // The next Run tries again.
      reject(new Error("Python could not load. Check your internet connection and try again."));
    };
    const timer = setTimeout(fail, LOAD_LIMIT);

    worker = new Worker(new URL("./pythonWorker.js", import.meta.url), { type: "module" });
    worker.onerror = fail;
    worker.onmessage = ({ data }) => {
      if (data.type === "ready") {
        clearTimeout(timer);
        resolve();
      } else {
        fail();
      }
    };
  });

  return ready;
}

async function runOnce(code, { input = "", hidePrompts = false } = {}) {
  await loadPython();

  return new Promise((resolve) => {
    let output = "";
    let cut = false;

    const finish = (result) => {
      clearTimeout(timer);
      resolve({ output, cut, error: "", ...result });
    };

    // A worker in an endless loop cannot read messages, so we must remove it.
    const stop = (result) => {
      removeWorker();
      loadPython().catch(() => {}); // Get Python ready for the next run.
      finish(result);
    };

    const timer = setTimeout(
      () =>
        stop({
          error: `Stopped after ${TIME_LIMIT / 1000} seconds. Check your code for an endless loop.`,
        }),
      TIME_LIMIT,
    );

    worker.onerror = () => stop({ error: "Python stopped unexpectedly. Please run your code again." });
    worker.onmessage = ({ data }) => {
      if (data.type === "output") output += data.text;
      if (data.type === "cut") cut = true;
      if (data.type === "done") finish({ error: data.error });
      if (data.type === "failed") stop({ error: `Python stopped unexpectedly.\n${data.message}` });
    };
    worker.postMessage({ code, input, hidePrompts });
  });
}

// Runs one program at a time and gives back { output, error, cut }.
export function runPython(code, options) {
  const run = lastRun.then(() => runOnce(code, options));
  lastRun = run.catch(() => {});
  return run;
}
