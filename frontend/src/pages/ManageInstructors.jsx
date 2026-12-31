


import './ManageInstructors.css';
import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';

export default function ManageInstructors() {

  const navigate = useNavigate();
  const api = '/api/admin/instructor-provisions';

  const [instructors, setInstructors] = useState([]);
  const [fullName, setFullName] = useState('');
  const [subject, setSubject] = useState('');
  const [issued, setIssued] = useState(null);

  const [loading, setLoading] = useState(true);
  const [authorized, setAuthorized] = useState(false);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(false);

  useEffect(() => {

    const controller = new AbortController();

    async function loadInstructors() {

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
          throw new Error('Unable to load instructors');
        }

        setInstructors(await response.json());
        setAuthorized(true);

      } catch (err) {
        if (err.name !== 'AbortError') {
          setError('Unable to load instructors.');
        }

      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadInstructors();

    return () => controller.abort();

  }, [navigate]);

  const issueInstructor = async (e) => {

    e.preventDefault();
    setError('');
    setCopied(false);
    setCreating(true);

    try {
      const response = await authPost(api, {
        fullName: fullName.trim(),
        subject: subject.trim()
      });

      if (response.status === 401) {
        navigate('/admin/login', { replace: true });
        return;
      }

      if (response.status === 403) {
        setAuthorized(false);
        setInstructors([]);
        setIssued(null);
        setError('Administrator access is required.');
        return;
      }

      if (!response.ok) {
        setError('Unable to generate instructor ID.');
        return;
      }

      const data = await response.json();

      setIssued(data);

      setInstructors((previous) => [
        {
          id: data.id,
          fullName: data.fullName,
          subject: data.subject,
          status: 'UNACTIVATED',
          username: null,
          expiresAt: data.expiresAt
        },
        ...previous
      ]);

      setFullName('');
      setSubject('');

    } catch {
      setError('Unable to connect to the server.');

    } finally {
      setCreating(false);
    }
  };

  const copyId = async () => {

    try {
      await navigator.clipboard.writeText(
        issued.registrationId
      );

      setCopied(true);

    } catch {
      setError('Please select and copy the instructor ID manually.');
    }
  };

  const logout = async () => {

    try {
      const response = await authPost('/api/auth/logout', {});

      if (response.ok) {
        navigate('/login', { replace: true });
      } else {
        setError('Unable to log out.');
      }

    } catch {
      setError('Unable to connect to the server.');
    }
  };

  return (
    <div className="parent-register manage-instructors">

      <aside className="parent-sidebar">

        <div className="parent-logo">
          <span className="logo-icon">&#10022;</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ADMIN WORKSPACE</p>

        <p className="signin-text">
          <Link to="/account/profile">My Profile</Link>
        </p>

        <button
          className="logout-button"
          onClick={logout}
        >
          Logout
        </button>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>Manage Instructors</h1>
          <p>Provision company-approved instructor accounts</p>
        </header>

        {loading && <p>Loading instructors...</p>}

        {error && (
          <p role="alert" style={{ color: '#bc3156' }}>
            {error}
          </p>
        )}

        {authorized && (

          <div className="register-layout">

            <section className="register-card">

              <h2>Add Instructor</h2>

              <form onSubmit={issueInstructor}>

                <label htmlFor="instructorName">
                  Instructor full name
                </label>

                <input
                  id="instructorName"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Enter instructor's full name"
                  maxLength={100}
                  required
                  disabled={creating || !!issued}
                />

                <label htmlFor="subject">
                  Teaching subject
                </label>

                <input
                  id="subject"
                  value={subject}
                  onChange={(e) => setSubject(e.target.value)}
                  placeholder="Enter teaching subject"
                  maxLength={150}
                  required
                  disabled={creating || !!issued}
                />

                <button
                  className="create-button"
                  type="submit"
                  disabled={creating || !!issued}
                >
                  {creating
                    ? 'Generating...'
                    : 'Generate Instructor ID'}
                </button>

              </form>

              {issued && (
                <div className="issued-id-box">

                  <h3>Instructor ID generated</h3>

                  <p>
                    Copy and send this ID privately to the instructor.
                    It will only be shown here once.
                  </p>

                  <input
                    aria-label="Generated instructor ID"
                    value={issued.registrationId}
                    readOnly
                  />

                  <button
                    className="create-button"
                    onClick={copyId}
                  >
                    {copied ? 'Copied!' : 'Copy ID'}
                  </button>

                  <p>
                    Activation deadline:{' '}
                    {new Date(issued.expiresAt).toLocaleString()}
                  </p>

                  <button
                    type="button"
                    onClick={() => {
                      setIssued(null);
                      setCopied(false);
                    }}
                  >
                    Done
                  </button>

                </div>
              )}

            </section>

            <section className="register-card">

              <h2>Instructor Accounts</h2>

              {instructors.length === 0
                ? <p>No instructors provisioned yet.</p>
                : instructors.map((instructor) => (

                  <article
                    className="instructor-record"
                    key={instructor.id}
                  >

                    <h3>{instructor.fullName}</h3>

                    <p>{instructor.subject}</p>

                    <span
                      className={
                        `instructor-status status-${instructor.status.toLowerCase()}`
                      }
                    >
                      {instructor.status}
                    </span>

                    {instructor.username && (
                      <p>ID: {instructor.username}</p>
                    )}

                  </article>
                ))
              }

            </section>

          </div>

        )}

      </main>

    </div>
  );
}
