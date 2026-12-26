import MediaPreview from "./MediaPreview.jsx";

/** Read only view of one piece of work. Only the parts the instructor asked for are shown. */
export default function ReviewWork({ asked, code, explanation, file, media, loadMedia, mediaKey }) {
  return (
    <div className="space-y-4">
      {asked.needsCode && (
        <div className="space-y-1.5">
          <h3 className="text-sm font-semibold">Code</h3>
          <pre className="mono overflow-x-auto whitespace-pre-wrap break-words rounded-xl bg-[#16213F] px-[18px] py-4 text-[13px] leading-relaxed text-[#DCE6FF]">
            {code || "No code added"}
          </pre>
        </div>
      )}
      {asked.needsExplanation && (
        <div className="space-y-1.5">
          <h3 className="text-sm font-semibold">Explanation</h3>
          <p className="whitespace-pre-wrap break-words text-[15px] leading-relaxed text-[#3D4866]">
            {explanation || "No explanation added"}
          </p>
        </div>
      )}
      {asked.needsMedia && (
        <div className="space-y-1.5">
          <h3 className="text-sm font-semibold">Photo or video</h3>
          {file || media ? (
            <MediaPreview key={mediaKey} file={file} load={loadMedia} type={media?.type} name={media?.name} />
          ) : (
            <p className="text-[15px] text-[#3D4866]">No photo or video added</p>
          )}
        </div>
      )}
    </div>
  );
}
