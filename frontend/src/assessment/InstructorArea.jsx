import { ClipboardList, FilePlus, FolderOpen, PenLine } from "lucide-react";
import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "../components/Layout.jsx";
import AssignmentBuilder from "./pages/AssignmentBuilder.jsx";
import AssignmentList from "./pages/AssignmentList.jsx";
import AssignmentSubmissions from "./pages/AssignmentSubmissions.jsx";
import QuizBuilder from "./pages/QuizBuilder.jsx";
import QuizList from "./pages/QuizList.jsx";

const LINKS = [
  ["/instructor/quizzes", "My quizzes", ClipboardList],
  ["/instructor/create-quiz", "Create quiz", PenLine],
  ["/instructor/assignments", "My assignments", FolderOpen],
  ["/instructor/create-assignment", "Create assignment", FilePlus],
];

// DEMO ONLY: this area has no login check yet. The server decides who may use the data.
export default function InstructorArea() {
  return (
    <Layout links={LINKS} accountLabel="Instructor demo account">
      <Routes>
        <Route path="quizzes" element={<QuizList />} />
        <Route path="create-quiz" element={<QuizBuilder />} />
        <Route path="quizzes/:id" element={<QuizBuilder />} />
        <Route path="assignments" element={<AssignmentList />} />
        <Route path="create-assignment" element={<AssignmentBuilder />} />
        <Route path="assignments/:id" element={<AssignmentBuilder />} />
        <Route path="assignments/:id/submissions" element={<AssignmentSubmissions />} />
        <Route path="*"element={<Navigate to="/instructor/quizzes" replace />} />
      </Routes>
    </Layout>
  );
}
