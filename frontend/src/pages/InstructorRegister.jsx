import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';
import PasswordField from '../components/PasswordField.jsx';

function InstructorRegister() {

  const navigate = useNavigate();
const [confirmPassword, setConfirmPassword] = useState('');
  const [formData, setFormData] = useState({
    fullName: '',
    username: '',
    password: '',
    specialization: ''
  });

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    setError('');
    setSuccess('');
    if (formData.password !== confirmPassword) {
  setError('Passwords do not match.');
  return;
}

    if (
      [...formData.password].length < 15 ||
      new TextEncoder().encode(formData.password).length > 72
    ) {
      setError('Password must contain at least 15 characters and no more than 72 UTF-8 bytes.');
      return;
    }

    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/register/instructor',
        formData
      );

      if (response.ok) {
        setSuccess(
          'Instructor application submitted successfully! Please wait for Admin approval before signing in.'
        );

        setFormData({
          fullName: '',
          username: '',
          password: '',
          specialization: ''
        });

      } else if (response.status === 409) {
        setError('Unable to create account. Username may already exist.');

      } else if (response.status === 400) {
        setError('Invalid registration details.');

      } else {
        setError('Registration failed. Please try again.');
      }

    } catch (error) {
      setError('Unable to connect to the server.');

    } finally {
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
          <span className="logo-icon">&#10022;</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ACCOUNT ACCESS</p>

        <button
          className="logout-button"
          type="button"
          onClick={handleLogout}
        >
          &#8618; Logout
        </button>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>Instructor Register</h1>
          <p>Create your secure instructor account</p>
        </header>

        <div className="register-layout">

          <section className="register-card">

            <h2>Complete registration</h2>

            <form onSubmit={handleSubmit}>

              <label htmlFor="fullName">Full name</label>

              <input
                id="fullName"
                name="fullName"
                type="text"
                placeholder="Enter your name"
                value={formData.fullName}
                onChange={handleChange}
                maxLength={100}
                required
              />

              <label htmlFor="username">Username</label>

              <input
                id="username"
                name="username"
                type="text"
                placeholder="Choose username"
                value={formData.username}
                onChange={handleChange}
                autoComplete="username"
                minLength={3}
                maxLength={50}
                required
              />

              <label htmlFor="password">Password</label>

              <PasswordField
                id="password"
                name="password"

                placeholder="Create password (15+ characters)"
                value={formData.password}
                onChange={handleChange}
                autoComplete="new-password"
                minLength={15}
                required
              />
              <label htmlFor="confirmPassword">
  Retype your password
</label>

<PasswordField
  id="confirmPassword"
  value={confirmPassword}
  onChange={(e) => setConfirmPassword(e.target.value)}
  placeholder="Confirm password"
  autoComplete="new-password"
  required
/>

{confirmPassword && (
  <p style={{
    fontSize: '12px',
    color: formData.password === confirmPassword
      ? '#169b76'
      : '#bc3156'
  }}>
    {formData.password === confirmPassword
      ? 'Passwords match'
      : 'Passwords do not match'}
  </p>
)}

              <label htmlFor="specialization">
                Teaching specialization
              </label>

              <input
                id="specialization"
                name="specialization"
                type="text"
                placeholder="Robotics / Programming"
                value={formData.specialization}
                onChange={handleChange}
                maxLength={150}
                required
              />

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

              <p className="signin-text">
                Already have an account?{' '}
                <Link to="/instructor/login">Sign in</Link>
              </p>

              <button
                className="create-button"
                type="submit"
                disabled={loading}
              >
                {loading
                  ? 'Submitting application...'
                  : 'Create Instructor account \u2192'}
              </button>

            </form>

          </section>

          <section className="parent-info-card">
            <h2>Instructor portal</h2>

            <p>
              Teaching, grading, and learner analytics
            </p>

            <span className="portal-note">
              Administrator approval required
            </span>
          </section>

        </div>

      </main>

    </div>
  );
}

export default InstructorRegister;