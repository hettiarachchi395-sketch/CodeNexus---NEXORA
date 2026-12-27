import { useCallback, useEffect, useState } from "react";
import { Card, Notice, Section } from "../components/ui.jsx";
import ClassRoom from "../components/live/ClassRoom.jsx";
import ClassSchedule from "../components/live/ClassSchedule.jsx";
import DemoUserChooser from "../components/live/DemoUserChooser.jsx";
import JoinClass from "../components/live/JoinClass.jsx";
import { chooseDemoUser, clearDemoUser, isDemoChoice } from "../lib/demoUser.js";
import { liveApi } from "../lib/liveApi.js";

const REFRESH_MS = 2000;

/** What to show before anything can be listed: who am I, and which classes are there? */
async function loadPage() {
  try {
    const user = await liveApi.me();
    return { user, classes: await liveApi.schedule() };
  } catch (e) {
    if (e.status !== 401) throw e;
    try {
      // Only a backend in demo mode has this list.
      return { demoUsers: await liveApi.demoUsers() };
    } catch (listError) {
      if (listError.status === 404) throw e; // Not demo mode: show "Please sign in first."
      throw listError;
    }
  }
}

export default function Live() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [chosenId, setChosenId] = useState(null); // the class on the "Ready to join?" screen
  const [room, setRoom] = useState(null); // the class we are in
  const [message, setMessage] = useState("");
  const [reload, setReload] = useState(0);
  const inRoom = room !== null;

  // Refresh the schedule every 2 seconds. This also recovers when the backend comes back.
  useEffect(() => {
    if (inRoom) return undefined;
    let timer;
    let stopped = false;
    const refresh = async () => {
      try {
        const next = await loadPage();
        if (stopped) return;
        setData(next);
        setError("");
      } catch (e) {
        if (stopped) return;
        setError(e.message);
      }
      timer = setTimeout(refresh, REFRESH_MS);
    };
    refresh();
    return () => {
      stopped = true;
      clearTimeout(timer);
    };
  }, [inRoom, reload]);

  const onLeft = useCallback((text) => {
    setRoom(null);
    setChosenId(null);
    setMessage(text);
  }, []);

  if (room) return <ClassRoom liveClass={room.liveClass} joined={room.joined} onLeft={onLeft} />;

  const chosen = data?.classes?.find((c) => c.id === chosenId && c.status === "LIVE");
  if (chosen && !error) {
    return (
      <JoinClass
        liveClass={chosen}
        user={data.user}
        onJoined={(joined) => setRoom({ liveClass: chosen, joined })}
        onBack={() => setChosenId(null)}
      />
    );
  }

  const choose = (key) => {
    chooseDemoUser(key);
    setData(null);
    setReload((n) => n + 1);
  };

  const changeUser = () => {
    clearDemoUser();
    setData(null);
    setMessage("");
    setReload((n) => n + 1);
  };

  return (
    <Section title="Live classroom" subtitle="Join your class here. Your attendance is saved automatically.">
      {error && (
        <div role="alert">
          <Card>
            <h2 className="panel-title">We cannot show your classes</h2>
            <p className="muted mt-2">{error} This page keeps trying.</p>
          </Card>
        </div>
      )}
      {!error && !data && <p className="muted">Loading your classes...</p>}
      {!error && data?.demoUsers && <DemoUserChooser users={data.demoUsers} onChoose={choose} />}
      {!error && data?.user && (
        <>
          {message && <div role="status"><Notice>{message}</Notice></div>}
          <ClassSchedule
            classes={data.classes}
            isStudent={data.user.role === "STUDENT"}
            onOpen={(id) => {
              setMessage("");
              setChosenId(id);
            }}
          />
          {isDemoChoice() && (
            <p className="muted">
              Demo user: {data.user.name}.{" "}
              <button className="font-bold underline" onClick={changeUser}>Change</button>
            </p>
          )}
        </>
      )}
    </Section>
  );
}
