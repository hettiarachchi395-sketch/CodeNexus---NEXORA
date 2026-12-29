import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';
import PasswordField from '../components/PasswordField.jsx';
function AdminRegister() {

  const navigate = useNavigate();
const [confirmPassword, setConfirmPassword] = useState('');
  const [formData, setFormData] = useState({
    fullName: '',
    invitationCode: '',
    username: '',
    password: ''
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
    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/register/admin',
        formData
      );

      if (response.ok) {
        setSuccess('Admin account created successfully!');

        setFormData({
          fullName: '',
          invitationCode: '',
          username: '',
          password: ''
        });

      } else if (response.status === 409) {
        setError('Username already exists.');

      } else if (response.status === 400) {
        setError('Invalid registration details or invitation code.');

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
          <h1>Admin Register</h1>
          <p>Create your secure admin account</p>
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
                required
              />

              <label htmlFor="invitationCode">
                Admin invitation code
              </label>

              <input
                id="invitationCode"
                name="invitationCode"
                type="password"
                placeholder="Enter invitation code"
                value={formData.invitationCode}
                onChange={handleChange}
                autoComplete="off"
                minLength={22}
                maxLength={22}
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
                required
              />

              <label htmlFor="password">Password</label>

             <PasswordField
                id="password"
                name="password"

                placeholder="Create password"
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
                <Link to="/admin/login">Sign in</Link>
              </p>

              <button
                className="create-button"
                type="submit"
                disabled={loading}
              >
                {loading
                  ? 'Creating account...'
                  : 'Create Admin account →'}
              </button>

            </form>

          </section>

          <section className="parent-info-card">
            <h2>Admin portal</h2>
            <p>Access policies and system governance</p>

            <span className="portal-note">
              Demo workflow · Role-specific routing
            </span>
          </section>

        </div>

      </main>

    </div>
  );
}

export default AdminRegister;