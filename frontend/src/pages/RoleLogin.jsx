import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';

function RoleLogin({
  role,
  title,
  description,
  registerPath
}) {

  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError('');
    setSuccess('');
    setLoading(true);

    try {
      const response = await authPost('/api/auth/login', {
        username,
        password
      });

      if (!response.ok) {
        setError(
          response.status === 401
            ? 'Invalid username or password.'
            : 'Login failed. Please try again.'
        );

        return;
      }

      const user = await response.json();

      if (user.role !== role) {

        const logoutResponse =
          await authPost('/api/auth/logout', {});

        setError(
          logoutResponse.ok
            ? `Please use a ${title} account.`
            : 'Unable to end the session.'
        );

        return;
      }

      if (role === 'ADMIN') {
  navigate('/admin/instructor-applications', {
    replace: true
  });
  return;
}

setSuccess(`${title} login successful!`);

    } catch (error) {
      setError('Unable to connect to the server.');

    } finally {
      setPassword('');
      setLoading(false);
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
          <span className="logo-icon">✦</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ACCOUNT ACCESS</p>

        <button
          className="logout-button"
          type="button"
          onClick={handleLogout}
        >
          ↪ Logout
        </button>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>{title} Login</h1>
          <p>Sign in to your {title.toLowerCase()} workspace</p>
        </header>

        <div className="register-layout">

          <section className="register-card">

            <h2>Welcome back</h2>

            <form onSubmit={handleSubmit}>

              <label htmlFor="username">Username</label>

              <input
                id="username"
                type="text"
                placeholder="Enter username"
                autoComplete="username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />

              <label htmlFor="password">Password</label>

              <input
                id="password"
                type="password"
                placeholder="Enter password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />

              {error && (
                <p role="alert" style={{ color: 'red' }}>
                  {error}
                </p>
              )}

              {success && (
  <>
    <p role="status" style={{ color: 'green' }}>
      {success}
    </p>

    <p className="signin-text">
      <Link to="/account/profile">
        Open My Profile &#8594;
      </Link>
    </p>
  </>
)}
              <button
                className="create-button"
                type="submit"
                disabled={loading}
              >
                {loading
                  ? 'Signing in...'
                  : `Sign in as ${title} →`}
              </button>

              <p className="signin-text">
                New here?{' '}
                <Link to={registerPath}>
                  Create an account
                </Link>
              </p>

             <Link to={`/${role.toLowerCase()}/forgot-password`}>
                   Forgot password?
                  </Link>

            </form>

          </section>

          <section className="parent-info-card">
            <h2>{title} portal</h2>
            <p>{description}</p>
          </section>

        </div>

      </main>

    </div>
  );
}

export default RoleLogin;