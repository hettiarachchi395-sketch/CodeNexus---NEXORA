// Turns server data into one general "work item" shape for the Assessments dashboard.

export const FILTERS = [
  ["all", "All"],
  ["todo", "To do"],
  ["submitted", "Submitted"],
  ["closed", "Closed"],
];

const QUIZ_STATES = {
  NOT_STARTED: { group: "todo", status: "To do", action: "Start" },
  IN_PROGRESS: { group: "todo", status: "In progress", action: "Continue" },
  SUBMITTED: { group: "submitted", status: "Submitted", action: "View" },
  CLOSED: { group: "closed", status: "Closed", action: null },
};

const ASSIGNMENT_STATES = {
  NOT_STARTED: { group: "todo", status: "To do", action: "Start" },
  DRAFT: { group: "todo", status: "Draft saved", action: "Continue" },
  SUBMITTED: { group: "submitted", status: "Submitted", action: "View" },
  GRADED: { group: "submitted", status: "Graded", action: "View" },
  CLOSED: { group: "closed", status: "Closed", action: "View" },
};

const plural = (count, word) => `${count} ${word}${count === 1 ? "" : "s"}`;

export const quizToWorkItem = (quiz) => ({
  ...QUIZ_STATES[quiz.state],
  key: `quiz-${quiz.id}`,
  id: quiz.id,
  type: "Quiz",
  title: quiz.title,
  course: quiz.courseName,
  dueAt: quiz.deadline,
  marks:
    quiz.earnedMarks === null ? `${quiz.totalMarks} marks` : `${quiz.earnedMarks} of ${quiz.totalMarks} marks`,
  details: `${quiz.courseName}. ${plural(quiz.questionCount, "question")}, ${plural(quiz.timeLimitMinutes, "minute")}, ${quiz.totalMarks} marks`,
  // The quiz screen itself lives at /student/quiz.
  path: `/student/quiz?quiz=${quiz.id}`,
});

export const assignmentToWorkItem = (assignment) => ({
  ...ASSIGNMENT_STATES[assignment.state],
  key: `assignment-${assignment.id}`,
  id: assignment.id,
  type: "Assignment",
  title: assignment.title,
  course: assignment.courseName,
  dueAt: assignment.deadline,
  marks:
    assignment.earnedMarks == null
      ? `${assignment.totalMarks} marks`
      : `${assignment.earnedMarks} of ${assignment.totalMarks} marks`,
  details: `${assignment.courseName}. Assignment, ${assignment.totalMarks} marks`,
  path: `/student/assignments/${assignment.id}`,
});

const GROUP_ORDER = { todo: 0, submitted: 1, closed: 2 };

/** To do comes first, nearest deadline on top. Finished and closed work shows the newest first. */
export const sortWorkItems = (items) =>
  [...items].sort((a, b) => {
    if (a.group !== b.group) return GROUP_ORDER[a.group] - GROUP_ORDER[b.group];
    const difference = new Date(a.dueAt) - new Date(b.dueAt);
    return a.group === "todo" ? difference : -difference;
  });

export const filterWorkItems = (items, filter, search) => {
  const words = search.trim().toLowerCase();
  return items.filter(
    (item) =>
      (filter === "all" || item.group === filter) &&
      `${item.title} ${item.course} ${item.type}`.toLowerCase().includes(words),
  );
};

/** The open quiz or assignment with the nearest deadline, or nothing. */
export const nextOpenItem = (items, now = new Date()) =>
  sortWorkItems(items).find((item) => item.group === "todo" && new Date(item.dueAt) > now) ?? null;

/** "today at 11:59 PM" or "28 Dec 2026, 5:00 PM", in the student's own time zone. */
export const formatDue = (iso, now = new Date()) => {
  const date = new Date(iso);
  if (date.toDateString() === now.toDateString()) {
    return "today at " + date.toLocaleTimeString([], { timeStyle: "short" });
  }
  return date.toLocaleString([], { dateStyle: "medium", timeStyle: "short" });
};
