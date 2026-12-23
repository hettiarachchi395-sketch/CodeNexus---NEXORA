export default function OutputPanel({ status, result, check }) {
  let hint = "";
  if (status) hint = status;
  else if (!result) hint = "Press Run to see your output here.";
  else if (!result.output && !result.error) hint = "Your program finished but printed nothing.";

  return (
    <>
      <div className="rounded-[23px] bg-[#17233f] p-5 shadow-soft" aria-live="polite">
        <h2 className="font-bold text-white">Output</h2>
        <div className="mono mt-3 max-h-[420px] min-h-[170px] overflow-auto text-sm leading-6">
          {hint && <p className="text-[#a7b8d8]">{hint}</p>}
          {!status && result && (
            <>
              <pre className="mono whitespace-pre-wrap break-words text-[#a2ebc7]">{result.output}</pre>
              {result.cut && <p className="text-[#ffd48a]">The output was too long, so the rest is not shown.</p>}
              {result.error && (
                <pre className="mono whitespace-pre-wrap break-words text-[#ffb3bf]">{result.error}</pre>
              )}
            </>
          )}
        </div>
      </div>

      {check && (
        <p
          role="status"
          className={
            "rounded-xl px-4 py-3 " +
            (check.passed ? "bg-emerald-50 text-emerald-800" : "bg-rose-50 text-rose-800")
          }
        >
          {check.message}
        </p>
      )}
    </>
  );
}
