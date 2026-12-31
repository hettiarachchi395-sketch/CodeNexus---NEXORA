import { useState } from 'react';
import { Link } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import PasswordField from '../components/PasswordField.jsx';
import './ParentRegister.css';

function InstructorRegister() {
  const [registrationId, setRegistrationId] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (loading || success) return;

    setError('');

    const normalizedId = registrationId.trim().toUpperCase();

    if (!/^INS-[A-HJ-NP-Z2-9]{20}$/.test(normalizedId)) {
      setError('Enter a valid company-issued Instructor ID.');
      return;
    }

    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    if (
      [...password].length < 15 ||
      new TextEncoder().encode(password).length > 72
    ) {
      setError(
        'Password must contain at least 15 characters and no more than 72 UTF-8 bytes.'
      );
      return;
    }

    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/register/instructor',
        {
          registrationId: normalizedId,
          password
        }
      );

      if (response.ok) {
        setSuccess(
          'Instructor account activated successfully! You can now sign in using your Instructor ID.'
        );

        setRegistrationId('');
        setPassword('');
        setConfirmPassword('');

      } else if (response.status === 400 ||
                 response.status === 409) {
        setError(
          'Invalid, expired, or already used Instructor ID.'
        );

      } else {
        setError('Account activation failed. Please try again.');
      }

    } catch (error) {
      setError('Unable to connect to the server.');

    } finally {
      setLoading(false);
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

        <Link className="logout-button" to="/login">
          Back to Sign in
        </Link>

      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>Instructor Registration</h1>
          <p>Activate your company-authorized instructor account</p>
        </header>

        <div className="register-layout">

          <section className="register-card">

            <h2>Activate your account</h2>

            <form onSubmit={handleSubmit}>

              <label htmlFor="registrationId">
                Company-issued Instructor ID
              </label>

              <input
                id="registrationId"
                type="text"
                placeholder="Enter your Instructor ID"
                value={registrationId}
                onChange={(e) => setRegistrationId(e.target.value)}
                autoComplete="username"
                spellCheck={false}
                maxLength={24}
                disabled={loading || Boolean(success)}
                required
              />

              <label htmlFor="password">Password</label>

              <PasswordField
                id="password"
                name="password"
                placeholder="Create password (15+ characters)"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete="new-password"
                minLength={15}
                disabled={loading || Boolean(success)}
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
                disabled={loading || Boolean(success)}
                required
              />

              {confirmPassword && (
                <p style={{
                  fontSize: '12px',
                  color: password === confirmPassword
                    ? '#169b76'
                    : '#bc3156'
                }}>
                  {password === confirmPassword
                    ? '✓ Passwords match'
                    : 'Passwords do not match'}
                </p>
              )}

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

              <p className="signin-text">
                Already have an account?{' '}
                <Link to="/instructor/login">Sign in</Link>
              </p>

              <button
                className="create-button"
                type="submit"
                disabled={loading || Boolean(success)}
              >
                {loading
                  ? 'Activating account...'
                  : success
                    ? 'Account activated ✓'
                    : 'Activate Instructor Account →'}
              </button>

            </form>

          </section>

          <section className="parent-info-card">

            <h2>Instructor Portal</h2>

            <p>
              Use the unique Instructor ID issued by your
              organization to activate your account.
              Your name and teaching subject are already
              registered in the system.
            </p>

            <span className="portal-note">
              Company-authorized access only
            </span>

          </section>

        </div>

      </main>

    </div>
  );
}

export default InstructorRegister;