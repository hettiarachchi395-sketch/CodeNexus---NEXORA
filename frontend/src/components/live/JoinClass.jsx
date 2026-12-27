import { useEffect, useRef, useState } from "react";
import { Card, Section } from "../ui.jsx";
import { liveApi } from "../../lib/liveApi.js";
import { initials } from "./format.js";

export default function JoinClass({ liveClass, user, onJoined, onBack }) {
  const [joining, setJoining] = useState(false);
  const [error, setError] = useState("");
  const open = useRef(true);

  useEffect(() => {
    open.current = true;
    return () => {
      open.current = false;
    };
  }, []);

  const join = async () => {
    setJoining(true);
    setError("");
    try {
      const joined = await liveApi.join(liveClass.id);
      // The student may have gone to another page while we waited.
      if (open.current) onJoined(joined);
      else liveApi.leave(liveClass.id).catch(() => {});
    } catch (e) {
      setError(e.message);
      setJoining(false);
    }
  };

  return (
    <Section
      title={liveClass.courseName}
      subtitle={`${liveClass.topic}, with ${liveClass.teacherName}`}
      action={<button className="btn-light" onClick={onBack}>Back to schedule</button>}
    >
      <div className="grid gap-5 lg:grid-cols-[1fr_320px]">
        <div className="relative grid min-h-[380px] place-items-center rounded-[23px] bg-[#17223b]">
          <span className="grid h-24 w-24 place-items-center rounded-full bg-[#5069ef] text-3xl font-bold text-white">
            {initials(user.name)}
          </span>
          <span className="absolute bottom-3 left-3 rounded-lg bg-black/30 px-3 py-1 text-sm text-white">
            {user.name}
          </span>
        </div>
        <Card className="self-start">
          <h2 className="panel-title">Ready to join?</h2>
          <p className="muted mt-2">Your attendance is saved when you join.</p>
          {error && <p role="alert" className="mt-3 text-sm text-[#b34154]">{error}</p>}
          <button className="btn mt-4 w-full" onClick={join} disabled={joining}>
            {joining ? "Joining..." : "Join class"}
          </button>
        </Card>
      </div>
    </Section>
  );
}
