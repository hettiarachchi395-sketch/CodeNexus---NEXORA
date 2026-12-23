// This file runs in a background thread (a web worker), so the page never freezes.
// Pyodide is the real Python interpreter, compiled to run in the browser.
const PYODIDE_URL = "https://cdn.jsdelivr.net/pyodide/v314.0.8/full/";
const MAX_OUTPUT = 20000;

// A small Python helper that runs the student's code.
// It returns the error text, or an empty string when there was no error.
const HELPER = `
import builtins, io, linecache, sys, traceback

class PageOutput(io.TextIOBase):
    def __init__(self, send):
        self.send = send

    def writable(self):
        return True

    def write(self, text):
        self.send(text)
        return len(text)

def run_student_code(code, typed_input, hide_prompts, send):
    sys.stdin = io.StringIO(typed_input)
    sys.stdout = sys.stderr = PageOutput(send)
    linecache.cache["main.py"] = (len(code), None, code.splitlines(True), "main.py")
    scope = {"__name__": "__main__"}
    if hide_prompts:
        scope["input"] = lambda prompt="": builtins.input()
    try:
        exec(compile(code, "main.py", "exec"), scope)
    except SystemExit as stop:
        return stop.code if isinstance(stop.code, str) else ""
    except BaseException as error:
        # tb_next skips this helper, so students only see their own lines.
        return "".join(traceback.format_exception(type(error), error, error.__traceback__.tb_next))
    return ""
`;

let runStudentCode;

async function load() {
  const { loadPyodide } = await import(/* @vite-ignore */ `${PYODIDE_URL}pyodide.mjs`);
  const pyodide = await loadPyodide({ indexURL: PYODIDE_URL });
  pyodide.runPython(HELPER);
  runStudentCode = pyodide.globals.get("run_student_code");
}

load()
  .then(() => self.postMessage({ type: "ready" }))
  .catch((error) => self.postMessage({ type: "failed", message: String(error) }));

self.onmessage = ({ data }) => {
  let sent = 0;
  let cut = false;

  const send = (text) => {
    const part = text.slice(0, MAX_OUTPUT - sent);
    if (part.length < text.length && !cut) {
      cut = true;
      self.postMessage({ type: "cut" });
    }
    if (!part) return;
    sent += part.length;
    self.postMessage({ type: "output", text: part });
  };

  try {
    const error = runStudentCode(data.code, data.input, data.hidePrompts, send);
    self.postMessage({ type: "done", error });
  } catch (error) {
    // Python itself broke, for example from very deep recursion.
    self.postMessage({ type: "failed", message: String(error) });
  }
};
