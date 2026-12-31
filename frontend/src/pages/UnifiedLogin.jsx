import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { GraduationCap, ArrowRight } from 'lucide-react';
import { authPost } from '../app/authApi.js';
import PasswordField from '../components/PasswordField.jsx';
import './UnifiedAuth.css';

export default function UnifiedLogin({ onLogin }) {

  const navigate = useNavigate();
  const location = useLocation();

  const course = new URLSearchParams(location.search).get('course');

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {

    e.preventDefault();

    if (loading) return;

    setError('');
    setLoading(true);

    try {

      const response = await authPost('/api/auth/login', {
        username: identifier.trim(),
        password
      });

      if (!response.ok) {

        setError(
          response.status === 401
            ? 'Invalid login ID or password.'
            : 'Unable to sign in. Please try again.'
        );

        return;
      }

      const user = await response.json();

      const destinations = {
        STUDENT: course
          ? '/student/courses/' + encodeURIComponent(course)
          : '/student',

        ADMIN: '/admin/instructors',

        PARENT: '/account/profile',

        INSTRUCTOR: '/account/profile'
      };

      const destination = destinations[user.role];

      if (!destination) {
        setError('Unknown account role.');
        return;
      }

      onLogin(user);

      navigate(destination, { replace: true });

    } catch (error) {

      setError('Unable to connect to the server.');

    } finally {

      setPassword('');
      setLoading(false);
    }
  };

  return (

    <main className="nexora-auth">

      <section className="nexora-auth-card">

        <div className="nexora-auth-brand">
          <span className="nexora-auth-logo">
            <GraduationCap size={27} />
          </span>

          <span>NEXORA</span>
        </div>

        <header className="nexora-auth-header">
          <h1>Welcome back</h1>
          <p>Sign in to your learning workspace.</p>
        </header>

        <form
          className="nexora-auth-form"
          onSubmit={handleSubmit}
        >

          <div className="nexora-auth-field">

            <label htmlFor="identifier">
              Username / NIC / Unique ID
            </label>

            <input
              id="identifier"
              type="text"
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              placeholder="Enter your login ID"
              autoComplete="username"
              spellCheck={false}
              maxLength={50}
              required
            />

          </div>

          <div className="nexora-auth-field">

            <label htmlFor="password">
              Password
            </label>

            <PasswordField
              id="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
              autoComplete="current-password"
              required
            />

          </div>

          <Link
            className="nexora-auth-forgot"
            to="/forgot-password"
          >
            Forgot password?
          </Link>

          {error && (
            <p className="nexora-auth-error" role="alert">
              {error}
            </p>
          )}

          <button
            type="submit"
            className="nexora-auth-primary"
            disabled={loading}
          >

            {loading ? 'Signing in...' : 'Sign in'}

            <ArrowRight size={18} />

          </button>

        </form>

        <p className="nexora-auth-footer">

          Don't have an account?{' '}

          <Link to={'/register' + location.search}>
            Register
          </Link>

        </p>

        <Link
          className="nexora-auth-guest"
          to="/home"
        >
          Explore courses as a guest
        </Link>

      </section>

    </main>
  );
}