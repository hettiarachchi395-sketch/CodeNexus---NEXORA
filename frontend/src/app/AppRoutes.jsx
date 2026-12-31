import {
  Navigate,
  Route,
  Routes,
  useLocation
} from 'react-router-dom';

import UnifiedLogin from '../pages/UnifiedLogin.jsx';
import UnifiedRegister from '../pages/UnifiedRegister.jsx';
import ForgotPasswordChoice from '../pages/ForgotPasswordChoice.jsx';

function AuthRedirect({ path, role }) {

  const location = useLocation();
  const params = new URLSearchParams(location.search);

  if (role) {
    params.set('role', role);
  }

  const search = params.toString();

  return (
    <Navigate
      to={path + (search ? '?' + search : '')}
      replace
    />
  );
}

export default function AppRoutes({
  pages,
  auth,
  setAuth,
  orders,
  setOrders,
  submissions,
  setSubmissions,
  quiz,
  setQuiz,
  reviews,
  setReviews,
  wrapGuest,
  wrapStudent,
}) {

  return (

    <Routes>

      {/* Main Authentication Pages */}

      <Route
        path="/"
        element={<UnifiedLogin onLogin={setAuth} />}
      />

      <Route
        path="/login"
        element={<UnifiedLogin onLogin={setAuth} />}
      />

      <Route
        path="/register"
        element={<UnifiedRegister />}
      />

      <Route
        path="/forgot-password"
        element={<ForgotPasswordChoice />}
      />

      <Route
        path="/:role/forgot-password"
        element={<pages.PasswordRecovery />}
      />

      {/* Previous Authentication Routes */}

      <Route
        path="/student/login"
        element={<AuthRedirect path="/login" />}
      />

      <Route
        path="/parent/login"
        element={<AuthRedirect path="/login" />}
      />

      <Route
        path="/instructor/login"
        element={<AuthRedirect path="/login" />}
      />

      <Route
        path="/admin/login"
        element={<AuthRedirect path="/login" />}
      />

      <Route
        path="/student/register"
        element={
          <AuthRedirect path="/register" role="student" />
        }
      />

      <Route
        path="/parent/register"
        element={
          <AuthRedirect path="/register" role="parent" />
        }
      />

      <Route
        path="/instructor/register"
        element={
          <AuthRedirect path="/register" role="instructor" />
        }
      />

      <Route
        path="/admin/register"
        element={<Navigate to="/login" replace />}
      />

      {/* Guest Pages */}

      <Route
        path="/home"
        element={wrapGuest(<pages.GuestHome />)}
      />

      <Route
        path="/catalogue"
        element={wrapGuest(<pages.Catalog guest />)}
      />

      {/* Account Profile */}

      <Route
        path="/account/profile"
        element={<pages.UserProfile />}
      />

      {/* Admin Pages */}

      <Route
        path="/admin/instructors"
        element={<pages.ManageInstructors />}
      />

      <Route
        path="/admin/instructor-applications"
        element={<Navigate to="/admin/instructors" replace />}
      />

      {/* Student Dashboard */}

      <Route
        path="/student"
        element={wrapStudent(
          <pages.Dashboard user={auth} orders={orders} />
        )}
      />

      <Route
        path="/student/courses"
        element={wrapStudent(
          <pages.Catalog guest={false} />
        )}
      />

      <Route
        path="/student/courses/:id"
        element={wrapStudent(
          <pages.CourseDetail
            reviews={reviews}
            setReviews={setReviews}
          />
        )}
      />

      <Route
        path="/student/learning"
        element={wrapStudent(<pages.Learning />)}
      />

      {/* Assignments */}

      <Route
        path="/student/assignments"
        element={wrapStudent(
          <pages.Assignments
            submissions={submissions}
            setSubmissions={setSubmissions}
          />
        )}
      />

      <Route
        path="/student/assignments/:id"
        element={wrapStudent(
          <pages.AssignmentDetail
            submissions={submissions}
            setSubmissions={setSubmissions}
          />
        )}
      />

      <Route
        path="/student/assignments/confirmation/:id"
        element={wrapStudent(<pages.Submitted />)}
      />

      {/* Quizzes and Recommendations */}

      <Route
        path="/student/quiz"
        element={wrapStudent(
          <pages.Quiz
            onResult={setQuiz}
            result={quiz}
          />
        )}
      />

      <Route
        path="/student/recommendations"
        element={wrapStudent(
          <pages.Recommendations quiz={quiz} />
        )}
      />

      {/* Leaderboards */}

      <Route
        path="/student/leaderboards"
        element={wrapStudent(<pages.Leaderboards />)}
      />

      <Route
        path="/student/leaderboards/:id"
        element={wrapStudent(<pages.Leaderboard />)}
      />

      <Route
        path="/student/review/:id"
        element={wrapStudent(
          <pages.Review
            reviews={reviews}
            setReviews={setReviews}
          />
        )}
      />

      {/* Learning Tools */}

      <Route
        path="/student/code"
        element={wrapStudent(<pages.CodeStudio />)}
      />

      <Route
        path="/student/circuit"
        element={wrapStudent(<pages.Circuit />)}
      />

      <Route
        path="/student/live"
        element={wrapStudent(<pages.Live />)}
      />

      <Route
        path="/student/videos"
        element={wrapStudent(<pages.Videos />)}
      />

      {/* Hardware Store */}

      <Route
        path="/student/store"
        element={wrapStudent(<pages.Store />)}
      />

      <Route
        path="/student/checkout/:id"
        element={wrapStudent(
          <pages.Checkout
            orders={orders}
            setOrders={setOrders}
          />
        )}
      />

      <Route
        path="/student/orders"
        element={wrapStudent(
          <pages.Orders orders={orders} />
        )}
      />

      {/* Notifications */}

      <Route
        path="/student/notifications"
        element={wrapStudent(<pages.Notifications />)}
      />

      {/* Fallback */}

      <Route
        path="*"
        element={<Navigate to="/" replace />}
      />

    </Routes>
  );
}