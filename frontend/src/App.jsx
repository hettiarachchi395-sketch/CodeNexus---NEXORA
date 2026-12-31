


import ManageInstructors from './pages/ManageInstructors.jsx';
import PasswordRecovery from './pages/PasswordRecovery.jsx';
import UserProfile from './pages/UserProfile.jsx';
import InstructorApprovals from "./pages/InstructorApprovals.jsx";
import InstructorRegister from "./pages/InstructorRegister.jsx";
import InstructorLogin from "./pages/InstructorLogin.jsx";
import AdminRegister from "./pages/AdminRegister.jsx";
import AdminLogin from "./pages/AdminLogin.jsx";
import RegisterChoice from "./pages/RegisterChoice.jsx";
import { Navigate, useNavigate, useLocation } from "react-router-dom";
import { useEffect, useState } from "react";
import { authPost } from "./app/authApi.js";
 import { usePersist } from "./app/storage.js";
 import AppRoutes from "./app/AppRoutes.jsx";
 import Layout from "./components/Layout.jsx";
 import { INITIAL_ORDERS } from "./data/appData.js";
 import GuestHome from "./pages/GuestHome.jsx";
 import Catalog from "./pages/Catalog.jsx";
 import LoginRegister from "./pages/LoginRegister.jsx";
 import ParentRegister from "./pages/ParentRegister.jsx";
 import ParentLogin from "./pages/ParentLogin.jsx";
 import CourseDetail from "./pages/CourseDetail.jsx";
 import Dashboard from "./pages/Dashboard.jsx";
 import Learning from "./pages/Learning.jsx";
 import Assignments from "./pages/Assignments.jsx";
 import AssignmentDetail from "./pages/AssignmentDetail.jsx";
 import Submitted from "./pages/Submitted.jsx";
 import Quiz from "./pages/Quiz.jsx";
 import Recommendations from "./pages/Recommendations.jsx";
 import Leaderboards, { Leaderboard } from "./pages/Leaderboards.jsx";
 import Review from "./pages/Review.jsx";
 import CodeStudio from "./pages/CodeStudio.jsx";
 import Circuit from "./pages/Circuit.jsx";
 import Live from "./pages/Live.jsx";
 import Videos from "./pages/Videos.jsx";
 import Store from "./pages/Store.jsx";
 import Checkout from "./pages/Checkout.jsx";
 import Orders from "./pages/Orders.jsx";
 import Notifications from "./pages/Notifications.jsx";

 const pages = {
   GuestHome,
   Catalog,
   LoginRegister,
   ParentRegister,
   AdminRegister,
   AdminLogin,
   InstructorApprovals,
   PasswordRecovery,
  InstructorRegister,
   InstructorLogin,
    ParentLogin,
    RegisterChoice,
   CourseDetail,
   Dashboard,
   Learning,
   Assignments,
   AssignmentDetail,
   ManageInstructors,
   Submitted,
   Quiz,
   Recommendations,
   Leaderboards,
   Leaderboard,
   Review,
   CodeStudio,
   Circuit,
   Live,
   Videos,
   Store,
   Checkout,
   Orders,
   Notifications,

UserProfile,
 };

 export default function App() {

  const navigate = useNavigate();
  const location = useLocation();

  const [session, setSession] = useState({
    key: null,
    user: null,
    error: false
  });

  const auth = session.key === location.key
    ? session.user
    : null;

  const setAuth = (user) => {
    setSession({
      key: location.key,
      user,
      error: false
    });
  };

  const [orders, setOrders] = usePersist(
    "nexora-demo-orders", INITIAL_ORDERS
  );

  const [submissions, setSubmissions] = usePersist(
    "nexora-demo-submissions", {}
  );

  const [quiz, setQuiz] = usePersist(
    "nexora-demo-quiz", null
  );

  const [reviews, setReviews] = usePersist(
    "nexora-demo-reviews", {}
  );

  useEffect(() => {

    const controller = new AbortController();

    async function checkSession() {

      try {
        const response = await fetch("/api/auth/me", {
          credentials: "same-origin",
          cache: "no-store",
          signal: controller.signal
        });

        if (response.status !== 401 && !response.ok) {
          throw new Error("Session verification failed");
        }

        const user = response.ok
          ? await response.json()
          : null;

        if (!controller.signal.aborted) {
          setSession({
            key: location.key,
            user,
            error: false
          });
        }

      } catch (error) {

        if (!controller.signal.aborted) {
          setSession({
            key: location.key,
            user: null,
            error: true
          });
        }
      }
    }

    checkSession();

    return () => controller.abort();

  }, [location.key]);

  const logout = async () => {

    try {
      const response = await authPost("/api/auth/logout", {});

      if (!response.ok) {
        alert("Logout failed. Please try again.");
        return;
      }

      setAuth(null);
      navigate("/", { replace: true });

    } catch (error) {
      alert("Unable to connect to the server.");
    }
  };

  const wrapGuest = (page) => (
    <Layout student={false}>{page}</Layout>
  );

  const wrapStudent = (page) => {

    if (session.key !== location.key) {
      return <p className="p-8">Checking session...</p>;
    }

    if (session.error) {
      return (
        <p className="p-8">
          Unable to verify your session. Please refresh the page.
        </p>
      );
    }

    if (auth?.role !== "STUDENT") {
      return <Navigate to="/login" replace />;
    }

    return (
      <Layout student onLogout={logout}>
        {page}
      </Layout>
    );
  };

  return (
    <AppRoutes
      pages={pages}
      auth={auth}
      setAuth={setAuth}
      orders={orders}
      setOrders={setOrders}
      submissions={submissions}
      setSubmissions={setSubmissions}
      quiz={quiz}
      setQuiz={setQuiz}
      reviews={reviews}
      setReviews={setReviews}
      wrapGuest={wrapGuest}
      wrapStudent={wrapStudent}
    />
  );
}
