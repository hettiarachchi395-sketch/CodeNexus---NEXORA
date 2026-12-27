import { Card } from "../ui.jsx";

// DEMO ONLY: shown when the backend says it is in demo mode and nobody is chosen.
export default function DemoUserChooser({ users, onChoose }) {
  return (
    <Card>
      <h2 className="panel-title">Choose who you are</h2>
      <p className="muted mt-2">
        Real sign-in is not connected to the live classroom yet. For this demo, pick a person. To try two
        students, pick a different one in each browser.
      </p>
      <div className="mt-4 flex flex-wrap gap-3">
        {users.map((user) => (
          <button key={user.key} className="btn-light" onClick={() => onChoose(user.key)}>
            {user.name} ({user.role === "INSTRUCTOR" ? "teacher" : "student"})
          </button>
        ))}
      </div>
    </Card>
  );
}
