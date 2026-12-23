import { useEffect, useRef, useState } from "react";

/**
 * Counts down the seconds the server said are left. It does not use the PC's date and time,
 * so a wrong clock does not matter. The server still checks the real limit.
 */
export default function QuizTimer({ seconds, onTimeUp }) {
  const [endsAt] = useState(() => performance.now() + seconds * 1000);
  const [left, setLeft] = useState(seconds);
  const onTimeUpRef = useRef(onTimeUp);
  onTimeUpRef.current = onTimeUp;

  useEffect(() => {
    let done = false;
    const tick = () => {
      const next = Math.max(0, Math.ceil((endsAt - performance.now()) / 1000));
      setLeft(next);
      if (next === 0 && !done) {
        done = true;
        clearInterval(interval);
        onTimeUpRef.current();
      }
    };
    const interval = setInterval(tick, 250);
    return () => clearInterval(interval);
  }, [endsAt]);

  const hours = Math.floor(left / 3600);
  const minutes = Math.floor(left / 60) % 60;
  const pad = (n) => String(n).padStart(2, "0");
  const clock = hours ? `${hours}:${pad(minutes)}:${pad(left % 60)}` : `${minutes}:${pad(left % 60)}`;

  return (
    <div
      role="timer"
      aria-label="Time left"
      className={
        "rounded-xl px-5 py-3 text-xl font-bold tabular-nums " +
        (left < 60 ? "bg-[#FCE8EC] text-[#A81F3A]" : "bg-white text-[#1B2654]")
      }
    >
      {clock} left
    </div>
  );
}
