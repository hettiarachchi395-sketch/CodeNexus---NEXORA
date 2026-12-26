import { useState } from "react";
import { MAX_MEDIA_BYTES, MEDIA_ACCEPT } from "../submissionApi.js";
import MediaPreview from "./MediaPreview.jsx";
import Message from "./Message.jsx";

const LANGUAGES = { PYTHON: "Python code", CPP: "C++ code" };

/** Step 2. Only the boxes the instructor asked for are shown. */
export default function WorkForm({ asked, code, explanation, file, media, loadMedia, mediaKey, onChange }) {
  const [fileError, setFileError] = useState("");

  const pick = (e) => {
    const picked = e.target.files[0] ?? null;
    if (picked && picked.size > MAX_MEDIA_BYTES) {
      setFileError("That file is larger than 20 MB. Choose a smaller one.");
      e.target.value = "";
      onChange({ file: null });
      return;
    }
    setFileError("");
    onChange({ file: picked });
  };

  return (
    <div className="space-y-3">
      {asked.needsCode && (
        <label className="block text-[15px] font-semibold">
          {LANGUAGES[asked.codeLanguage] ?? "Code"}
          <textarea
            spellCheck={false}
            maxLength={20000}
            value={code}
            onChange={(e) => onChange({ code: e.target.value })}
            className="mono mt-2 min-h-[210px] w-full resize-y rounded-xl bg-[#16213F] px-5 py-[18px] text-sm font-normal leading-relaxed text-[#DCE6FF]"
          />
        </label>
      )}
      {asked.needsExplanation && (
        <label className="block text-[15px] font-semibold">
          Explanation
          <textarea
            maxLength={5000}
            placeholder="Explain it in your own words"
            value={explanation}
            onChange={(e) => onChange({ explanation: e.target.value })}
            className="field mt-2 min-h-[110px] resize-y font-normal"
          />
        </label>
      )}
      {asked.needsMedia && (
        <div className="space-y-2">
          <label className="block text-[15px] font-semibold">
            Photo or video (JPG, PNG, WEBP, MP4, MOV or WEBM, up to 20 MB)
            <input
              type="file"
              accept={MEDIA_ACCEPT}
              onChange={pick}
              className="mt-2 w-full rounded-xl border-2 border-dashed border-[#AEBEF0] bg-[#F4F7FE] p-[18px] text-sm font-medium text-[#3D4866]"
            />
          </label>
          {fileError && <Message>{fileError}</Message>}
          {!file && media && <p className="muted">Your saved file is kept unless you choose another one.</p>}
          {(file || media) && (
            <MediaPreview key={mediaKey} file={file} load={loadMedia} type={media?.type} name={media?.name} />
          )}
        </div>
      )}
    </div>
  );
}
