import { ClipboardList, PenLine } from "lucide-react";
import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "../components/Layout.jsx";
import QuizBuilder from "./pages/QuizBuilder.jsx";
import QuizList from "./pages/QuizList.jsx";

const LINKS = [
  ["/instructor/quizzes", "My quizzes", ClipboardList],
  ["/instructor/create-quiz", "Create quiz", PenLine],
];

// DEMO ONLY: this area has no login check yet. The server decides who may use the data.
export default function InstructorArea() {
  return (
    <Layout links={LINKS} accountLabel="Instructor demo account">
      <Routes>
        <Route path="quizzes" element={<QuizList />} />
        <Route path="create-quiz" element={<QuizBuilder />} />
        <Route path="quizzes/:id" element={<QuizBuilder />} />
        <Route path="*" element={<Navigate to="/instructor/quizzes" replace />} />
      </Routes>
    </Layout>
  );
}
