import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';

export default function InstructorApprovals() {

  const navigate = useNavigate();

  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [approving, setApproving] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const api = '/api/admin/instructor-applications';

  useEffect(() => {

    const controller = new AbortController();

    async function loadApplications() {
      try {
        const response = await fetch(api, {
          credentials: 'same-origin',
          cache: 'no-store',
          signal: controller.signal
        });

        if (response.status === 401) {
          navigate('/admin/login', { replace: true });
          return;
        }

        if (response.status === 403) {
          setError('Only administrators can access this page.');
          return;
        }

        if (!response.ok) {
          setError('Unable to load applications.');
          return;
        }

        setApplications(await response.json());

      } catch (error) {
        if (!controller.signal.aborted) {
          setError('Unable to connect to the server.');
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadApplications();

    return () => controller.abort();

  }, [navigate]);

  const approveInstructor = async (id) => {

    setError('');
    setSuccess('');
    setApproving(id);

    try {
      const response = await authPost(
        `${api}/${id}/approve`,
        {}
      );

      if (response.ok) {
        setApplications(previous =>
          previous.filter(application => application.id !== id)
        );

        setSuccess('Instructor approved successfully!');

      } else if (
        response.status === 401 ||
        response.status === 403
      ) {
        setApplications([]);
        setError('Admin access is required.');

      } else {
        setError('Approval failed. Please refresh and try again.');
      }

    } catch (error) {
      setError('Unable to connect to the server.');

    } finally {
      setApproving(null);
    }
  };

  const handleLogout = async () => {
    try {
      const response = await authPost('/api/auth/logout', {});

      if (response.ok) {
        navigate('/');
      } else {
        setError('Unable to log out.');
      }
    } catch (error) {
      setError('Unable to connect to the server.');
    }
  };

  return (
    <div className="parent-register">

      <aside className="parent-sidebar">

        <div className="parent-logo">
          <span className="logo-icon">&#10022;</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ADMIN PORTAL</p>

        <button
          className="logout-button"
          onClick={handleLogout}
        >
          Logout
        </button>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>Instructor Applications</h1>
          <p>Review and approve pending instructors</p>
        </header>

        <section className="register-card">

          <h2>Pending Applications</h2>

          {loading && <p>Loading applications...</p>}

          {error && (
            <p role="alert" style={{ color: 'red' }}>
              {error}
            </p>
          )}

          {success && (
            <p role="status" style={{ color: 'green' }}>
              {success}
            </p>
          )}

          {!loading && !error && applications.length === 0 && (
            <p>No pending applications.</p>
          )}

          {applications.map(application => (

            <div
              key={application.id}
              style={{
                padding: '20px',
                marginTop: '16px',
                border: '1px solid #dce2f0',
                borderRadius: '12px'
              }}
            >

              <h3>{application.fullName}</h3>

              <p>Username: {application.username}</p>

              <p>Specialization: {application.specialization}</p>

              <p>Status: {application.status}</p>

              <button
                className="create-button"
                disabled={approving !== null}
                onClick={() => approveInstructor(application.id)}
              >
                {approving === application.id
                  ? 'Approving...'
                  : 'Approve Instructor'}
              </button>

            </div>

          ))}
          <p className="signin-text">
  <Link to="/account/profile">
    My Profile &#8594;
  </Link>
</p>

          <p className="signin-text">
            <Link to="/admin/login">Back to Admin Login</Link>
          </p>

        </section>

      </main>

    </div>
  );
}