import { useEffect, useState } from "react";
import { Check, Play } from "lucide-react";
import { usePersist } from "../app/storage.js";
import { Card, Section } from "../components/ui.jsx";
import CodeEditor from "../components/code/CodeEditor.jsx";
import OutputPanel from "../components/code/OutputPanel.jsx";
import TaskPanel from "../components/code/TaskPanel.jsx";
import { CODE_TASKS, PYTHON_EXAMPLE } from "../data/codeTasks.js";
import { loadPython, runPython } from "../lib/pythonRunner.js";

const LANGUAGES = ["Python", "C++", "Blockly"];

// Extra spaces at the end of a line, or empty lines at the end, are not mistakes.
const tidy = (text) =>
  text
    .split("\n")
    .map((line) => line.trimEnd())
    .join("\n")
    .trimEnd();

export default function CodeStudio() {
  const [lang, setLang] = useState("Python");
  const [code, setCode] = usePersist("nexora-code-python", PYTHON_EXAMPLE);
  const [input, setInput] = usePersist("nexora-code-input", "");
  const [done, setDone] = usePersist("nexora-code-done", {});
  const [taskId, setTaskId] = usePersist("nexora-code-task", CODE_TASKS[0].id);
  const [edited, setEdited] = useState(false);
  const [status, setStatus] = useState("");
  const [result, setResult] = useState(null);
  const [check, setCheck] = useState(null);

  const task = CODE_TASKS.find((t) => t.id === taskId) || CODE_TASKS[0];
  const busy = status !== "";

  // Start loading Python early, so the first Run is faster.
  useEffect(() => {
    loadPython().catch(() => {});
  }, []);

  const changeCode = (value) => {
    setCode(value);
    setEdited(true);
    setCheck(null);
  };

  const replaceCode = (value) => {
    changeCode(value);
    setResult(null);
  };

  // Shows the right status while the work happens, and any loading error after it.
  const withPython = async (work) => {
    setResult(null);
    setCheck(null);
    setStatus("Loading Python... The first time can take a few minutes on slow internet.");
    try {
      await loadPython();
      setStatus("Running...");
      await work();
    } catch (error) {
      setResult({ output: "", error: error.message });
    }
    setStatus("");
  };

  const run = () =>
    withPython(async () => {
      setResult(await runPython(code, { input }));
    });

  const checkTask = () =>
    withPython(async () => {
      for (const test of task.tests) {
        const answer = await runPython(code, { input: test.input, hidePrompts: true });
        setResult(answer);
        const when = test.input ? ` when the input is ${test.input}` : "";

        if (answer.error) {
          setCheck({ passed: false, message: `Your program did not finish correctly${when}. Read the message in Output.` });
          return;
        }
        if (answer.cut || tidy(answer.output) !== test.expected) {
          setCheck({ passed: false, message: `Not correct yet. The output is different from the answer${when}.` });
          return;
        }
      }
      setDone((old) => ({ ...old, [task.id]: true }));
      setCheck({ passed: true, message: `Correct. You finished "${task.title}".` });
    });

  const tabs = (
    <div className="flex rounded-2xl bg-[#dfe6fb] p-1">
      {LANGUAGES.map((name) => (
        <button
          key={name}
          aria-pressed={lang === name}
          onClick={() => setLang(name)}
          className={
            "rounded-xl px-4 py-2.5 font-semibold " +
            (lang === name ? "bg-white text-[#3e5bde]" : "text-[#5b6e96]")
          }
        >
          {name}
        </button>
      ))}
    </div>
  );

  return (
    <Section title="Code studio" subtitle="Write code, run it and check your answer." action={tabs}>
      {lang !== "Python" ? (
        <Card className="py-16 text-center">
          <h2 className="panel-title">Coming soon</h2>
          <p className="muted mt-2">{lang} is not ready yet. You can use Python now.</p>
        </Card>
      ) : (
        <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,7fr)_minmax(0,4fr)]">
          <Card className="min-w-0 overflow-hidden !p-0">
            <div className="flex items-center justify-between px-5 py-4">
              <h2 className="font-bold text-[#263970]">main.py</h2>
              {edited && <span className="muted">Saved</span>}
            </div>
            <CodeEditor value={code} onChange={changeCode} readOnly={busy} />
            <div className="flex flex-wrap gap-2 p-5">
              <button className="btn" onClick={run} disabled={busy}>
                <Play size={17} /> Run
              </button>
              <button className="btn-light" onClick={checkTask} disabled={busy}>
                <Check size={17} /> Check task
              </button>
              <button className="btn-light" onClick={() => replaceCode(PYTHON_EXAMPLE)} disabled={busy}>
                Load example
              </button>
              <button className="btn-light" onClick={() => replaceCode("")} disabled={busy}>
                Clear
              </button>
            </div>
          </Card>

          <div className="min-w-0 space-y-4">
            <TaskPanel
              tasks={CODE_TASKS}
              task={task}
              done={done}
              disabled={busy}
              onSelect={(id) => {
                setTaskId(id);
                setCheck(null);
              }}
            />
            <OutputPanel status={status} result={result} check={check} />
            <Card>
              <details>
                <summary className="cursor-pointer font-semibold text-[#263970]">Program input</summary>
                <label className="muted mt-3 block">
                  Type one line for each input() in your code, then press Run.
                  <textarea
                    className="field mono mt-2 min-h-[90px]"
                    value={input}
                    onChange={(e) => setInput(e.target.value)}
                  />
                </label>
              </details>
            </Card>
          </div>
        </div>
      )}
    </Section>
  );
}
