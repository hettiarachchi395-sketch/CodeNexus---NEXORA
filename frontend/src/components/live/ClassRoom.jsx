import { useEffect, useRef, useState } from "react";
import { LogOut } from "lucide-react";
import { Notice, Section } from "../ui.jsx";
import { liveApi } from "../../lib/liveApi.js";
import { students, time } from "./format.js";

const REFRESH_MS = 2000;

export default function ClassRoom({ liveClass, joined, onLeft }) {
  const [count, setCount] = useState(joined.studentCount);
  const [problem, setProblem] = useState("");
  const [leaving, setLeaving] = useState(false);
  const leaveLater = useRef(null);
  const left = useRef(false);
  const id = liveClass.id;

  // Every 2 seconds: tell the server we are still here, and get the new count.
  useEffect(() => {
    let timer;
    let stopped = false;
    const ping = async () => {
      try {
        const presence = await liveApi.ping(id);
        if (stopped) return;
        if (!presence.joined) {
          left.current = true;
          onLeft("You are no longer in the class. You can join again while it is live.");
          return;
        }
        setCount(presence.studentCount);
        setProblem("");
      } catch (e) {
        if (stopped) return;
        setProblem(`${e.message} Trying again...`);
      }
      timer = setTimeout(ping, REFRESH_MS);
    };
    timer = setTimeout(ping, REFRESH_MS);
    return () => {
      stopped = true;
      clearTimeout(timer);
    };
  }, [id, onLeft]);

  // Closing the tab or going to another page also counts as leaving.
  useEffect(() => {
    // In development React mounts twice, so wait a moment before leaving.
    clearTimeout(leaveLater.current);
    const leave = () => {
      if (!left.current) liveApi.leave(id).catch(() => {});
    };
    window.addEventListener("pagehide", leave);
    return () => {
      window.removeEventListener("pagehide", leave);
      leaveLater.current = setTimeout(leave, 0);
    };
  }, [id]);

  const leaveNow = async () => {
    setLeaving(true);
    try {
      await liveApi.leave(id);
      left.current = true;
      onLeft("You left the class. Your leave time is saved.");
    } catch (e) {
      setProblem(`${e.message} Your leave time is not saved yet.`);
      setLeaving(false);
    }
  };

  return (
    <Section title={liveClass.courseName} subtitle={`${students(count)} in class`}>
      {problem && <div role="alert"><Notice>{problem}</Notice></div>}
      <div className="grid min-h-[380px] place-items-center rounded-[23px] bg-[#17223b] p-6 text-center text-white">
        <div>
          <p className="text-xl font-bold">{liveClass.topic}, with {liveClass.teacherName}</p>
          <p className="mt-2 text-sm text-[#a9bbe0]">
            You joined at {time(joined.joinedAt)}. Video is not part of this version.
          </p>
        </div>
      </div>
      <div className="flex justify-center">
        <button className="btn-light !bg-[#fff0f2] !text-[#b34154]" onClick={leaveNow} disabled={leaving}>
          <LogOut size={17} /> Leave
        </button>
      </div>
    </Section>
  );
}
