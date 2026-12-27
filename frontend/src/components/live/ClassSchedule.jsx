import { Video } from "lucide-react";
import { Card } from "../ui.jsx";
import { CircuitPicture, CoursePicture } from "./pictures.jsx";
import { dayAndTime, students, time } from "./format.js";

export default function ClassSchedule({ classes, isStudent, onOpen }) {
  const live = classes.filter((c) => c.status === "LIVE");
  const coming = classes.filter((c) => c.status === "SCHEDULED");

  return (
    <>
      {live.length === 0 && (
        <Card>
          <p className="muted">No class is live right now.</p>
        </Card>
      )}

      {live.map((c) => (
        <div key={c.id} className="grid overflow-hidden rounded-[23px] bg-[#5069ef] text-white lg:grid-cols-[360px_1fr]">
          <div className="min-h-[200px] bg-[#dfe6ff]">
            <CircuitPicture />
          </div>
          <div className="p-7">
            <span className="rounded-lg bg-white px-3 py-1 text-xs font-bold text-[#b3304c]">Live now</span>
            <h2 className="mt-3 text-2xl font-extrabold">{c.courseName}</h2>
            <p className="mt-2">{c.topic}, with {c.teacherName}</p>
            <p className="mt-1 text-sm text-[#e0e6ff]">
              Started {time(c.startedAt)}, {students(c.studentCount)} in class
            </p>
            {isStudent ? (
              <button className="btn-light mt-4 !bg-white" onClick={() => onOpen(c.id)}>
                <Video size={17} /> Join class
              </button>
            ) : (
              <p className="mt-4 text-sm font-bold">The teacher page is not built yet.</p>
            )}
          </div>
        </div>
      ))}

      <h2 className="panel-title">Coming up</h2>
      <Card>
        {coming.length === 0 && <p className="muted">No classes are planned yet.</p>}
        <ul className="divide-y divide-[#dce5fa]">
          {coming.map((c) => (
            <li key={c.id} className="flex flex-wrap items-center gap-4 py-4 first:pt-0 last:pb-0">
              <CoursePicture courseName={c.courseName} />
              <div className="min-w-[200px] flex-1">
                <p className="font-bold">{c.courseName}</p>
                <p className="muted">{c.topic}, with {c.teacherName}</p>
              </div>
              <span className="text-sm">{dayAndTime(c.startsAt)}</span>
              <button className="btn-light" disabled title="Reminders are not available yet">
                Remind me
              </button>
            </li>
          ))}
        </ul>
      </Card>
    </>
  );
}
