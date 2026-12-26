import { useEffect, useState } from "react";
import Message from "./Message.jsx";

/**
 * Shows a photo or video. "file" is a file picked on this computer. Otherwise "load" downloads the
 * saved one: a plain <img src> could not send the user header. Give a new "key" when the file changes.
 */
export default function MediaPreview({ file, load, type, name }) {
  const [url, setUrl] = useState("");
  const [error, setError] = useState("");
  const [broken, setBroken] = useState(false);

  useEffect(() => {
    let active = true;
    let made = "";
    const show = (blob) => {
      if (!active) return;
      made = URL.createObjectURL(blob);
      setUrl(made);
    };
    if (file) show(file);
    else load().then(show).catch((e) => active && setError(e.message));
    return () => {
      active = false;
      if (made) URL.revokeObjectURL(made);
    };
  }, [file]);

  const kind = (file?.type || type || "").startsWith("video/") ? "video" : "image";

  return (
    <div className="space-y-2">
      <p className="break-all text-[15px] text-[#3D4866]">{file?.name ?? name}</p>
      {error && <Message>{error}</Message>}
      {!error && !url && <p className="muted">Loading preview...</p>}
      {url && !broken && kind === "image" && (
        <img src={url} alt={file?.name ?? name} onError={() => setBroken(true)} className="max-h-[360px] max-w-full rounded-xl" />
      )}
      {url && !broken && kind === "video" && (
        <video src={url} controls onError={() => setBroken(true)} className="max-h-[360px] max-w-full rounded-xl" />
      )}
      {broken && <p className="muted">This file cannot be previewed here.</p>}
      {url && (
        <a href={url} download={file?.name ?? name} className="inline-block text-sm font-semibold text-[#3148C4] underline">
          Download file
        </a>
      )}
    </div>
  );
}
