
import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import RecoveryEmailPanel from './RecoveryEmailPanel.jsx';
import './ParentRegister.css';
import './UserProfile.css';

const roleNames = {
  STUDENT: 'Student',
  PARENT: 'Parent',
  INSTRUCTOR: 'Instructor',
  ADMIN: 'Admin'
};

const backPaths = {
  STUDENT: '/student',
  PARENT: '/parent/login',
  INSTRUCTOR: '/instructor/login',
  ADMIN: '/admin/instructor-applications'
};

export default function UserProfile() {

  const navigate = useNavigate();

  const [profile, setProfile] = useState(null);
  const [fullName, setFullName] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {

    const controller = new AbortController();

    async function loadProfile() {
      try {
        const response = await fetch('/api/auth/profile', {
          credentials: 'same-origin',
          cache: 'no-store',
          signal: controller.signal
        });

        if (response.status === 401) {
          navigate('/login', { replace: true });
          return;
        }

        if (!response.ok) {
          throw new Error('Profile unavailable');
        }

        const data = await response.json();

        setProfile(data);
        setFullName(data.fullName);

      } catch (err) {
        if (err.name !== 'AbortError') {
          setError('Unable to load your profile.');
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadProfile();

    return () => controller.abort();

  }, [navigate]);

  const updateProfile = async (e) => {

    e.preventDefault();

    setError('');
    setSuccess('');

    if (!fullName.trim()) {
      setError('Please enter your full name.');
      return;
    }

    setSaving(true);

    try {
      const response = await authPost(
        '/api/auth/profile',
        {
          fullName: fullName.trim()
        }
      );

      if (response.status === 401) {
        navigate('/login', { replace: true });
        return;
      }

      if (!response.ok) {
        setError('Unable to update your profile.');
        return;
      }

      const updated = await response.json();

      setProfile((previous) => ({
        ...previous,
        fullName: updated.fullName
      }));

      setFullName(updated.fullName);
      setSuccess('Profile updated successfully!');

    } catch {
      setError('Unable to connect to the server.');

    } finally {
      setSaving(false);
    }
  };

  const refreshRecoveryEmail = async () => {

    const response = await fetch('/api/auth/profile', {
      credentials: 'same-origin',
      cache: 'no-store'
    });

    if (!response.ok) {
      throw new Error('Unable to refresh profile');
    }

    const updated = await response.json();

    setProfile((previous) => ({
      ...previous,
      recoveryEmail: updated.recoveryEmail,
      recoveryEmailVerified: updated.recoveryEmailVerified
    }));
  };

  const handleLogout = async () => {

    setLoggingOut(true);
    setError('');

    try {
      const response = await authPost('/api/auth/logout', {});

      if (response.ok || response.status === 401) {
        navigate('/', { replace: true });
      } else {
        setError('Unable to log out.');
      }

    } catch {
      setError('Unable to connect to the server.');

    } finally {
      setLoggingOut(false);
    }
  };

  if (loading) {
    return <p>Loading your profile...</p>;
  }

  if (!profile) {
    return (
      <div>
        <p role="alert">{error}</p>
        <Link to="/login">Return to sign in</Link>
      </div>
    );
  }

  const roleName = roleNames[profile.role] || profile.role;
  const backPath = backPaths[profile.role] || '/login';

  return (
    <div className="parent-register profile-page">

      <aside className="parent-sidebar">

        <div className="parent-logo">
          <span className="logo-icon">&#10022;</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ACCOUNT SETTINGS</p>

        <p className="signin-text">
          <Link to={backPath}>
            &#8592; Back to {roleName} portal
          </Link>
        </p>

        <button
          className="logout-button"
          onClick={handleLogout}
          disabled={loggingOut}
        >
          {loggingOut ? 'Logging out...' : 'Logout'}
        </button>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>My Profile</h1>
          <p>Manage your {roleName.toLowerCase()} account</p>
        </header>

        <div className="register-layout profile-layout">

          <section className="register-card profile-card">

            <h2>Personal Information</h2>

            <form onSubmit={updateProfile}>

              <label htmlFor="profileName">
                Full name
              </label>

              <input
                id="profileName"
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                maxLength={100}
                autoComplete="name"
                required
                disabled={saving}
              />

              <label htmlFor="profileUsername">
                Username
              </label>

              <input
                id="profileUsername"
                value={profile.username}
                readOnly
              />

              <label htmlFor="profileRole">
                Account role
              </label>

              <input
                id="profileRole"
                value={roleName}
                readOnly
              />

              <button
                className="create-button"
                type="submit"
                disabled={saving}
              >
                {saving ? 'Saving...' : 'Save Changes'}
              </button>

            </form>

            {error && (
              <p role="alert" style={{ color: '#bc3156' }}>
                {error}
              </p>
            )}

            {success && (
              <p role="status" style={{ color: '#169b76' }}>
                {success}
              </p>
            )}

          </section>

          <RecoveryEmailPanel
            key={profile.id}
            profile={profile}
            onVerified={refreshRecoveryEmail}
          />

        </div>

      </main>

    </div>
  );
}
