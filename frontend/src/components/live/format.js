export const time = (iso) =>
  new Date(iso).toLocaleTimeString("en-US", { hour: "numeric", minute: "2-digit" });

/** "Today, 4:00 PM", "Tomorrow, 4:00 PM" or "Friday, 5:30 PM". */
export function dayAndTime(iso) {
  const day = new Date(iso);
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  let name = day.toLocaleDateString("en-US", { weekday: "long" });
  if (day.toDateString() === new Date().toDateString()) name = "Today";
  if (day.toDateString() === tomorrow.toDateString()) name = "Tomorrow";
  return `${name}, ${time(iso)}`;
}

export const students = (count) => `${count} ${count === 1 ? "student" : "students"}`;

export const initials = (name) =>
  name.split(" ").map((word) => word[0]).join("").slice(0, 2).toUpperCase();
