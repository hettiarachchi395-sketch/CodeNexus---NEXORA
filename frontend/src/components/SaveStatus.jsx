// Says where the student's work is saved.
export default function SaveStatus({ status }) {
  const { state, message } = status;
  let text = "";
  if (state === "saving") text = "Saving...";
  if (state === "saved") text = "Saved";
  if (state === "local") text = "Saved in this browser only" + (message ? `. ${message}` : "");

  return (
    <span className="muted" role="status">
      {text}
    </span>
  );
}
