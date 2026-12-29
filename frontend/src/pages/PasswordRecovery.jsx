import './PasswordRecovery.css';
import { useState } from 'react';
import { Link, Navigate, useParams, useNavigate } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';

const roles = {
  student: 'Student',
  parent: 'Parent',
  instructor: 'Instructor',
  admin: 'Admin'
};

export default function PasswordRecovery() {
  const { role } = useParams();

  if (!Object.hasOwn(roles, role)) {
    return <Navigate to="/login" replace />;
  }

  return <RecoveryFlow key={role} role={role} />;
}

function RecoveryFlow({ role }) {

  const navigate = useNavigate();
  const title = roles[role];
  const loginPath = `/${role}/login`;

  const minPasswordLength =
    role === 'admin' || role === 'instructor' ? 15 : 8;

  const [step, setStep] = useState('request');
  const [identifier, setIdentifier] = useState('');
  const [challengeId, setChallengeId] = useState('');
  const [code, setCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const requestCode = async (e) => {
    e.preventDefault();

    setError('');
    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/recovery/password/request',
        {
          identifier: identifier.trim(),
          role: role.toUpperCase()
        }
      );

      if (!response.ok) {
        setError(
          response.status === 429
            ? 'Too many requests. Please try again later.'
            : 'Unable to request a recovery code. Please try again.'
        );
        return;
      }

      const data = await response.json();

      if (!data.challengeId) {
        setError('Unable to start account recovery.');
        return;
      }

      setChallengeId(data.challengeId);
      setCode('');
      setStep('reset');

    } catch {
      setError('Unable to connect to the server.');
    } finally {
      setLoading(false);
    }
  };

  const resetPassword = async (e) => {
    e.preventDefault();
    setError('');

    if (!/^[0-9]{6}$/.test(code)) {
      setError('Enter a valid 6-digit verification code.');
      return;
    }

    if (
      [...newPassword].length < minPasswordLength ||
      new TextEncoder().encode(newPassword).length > 72
    ) {
      setError(
        `Password must contain at least ${minPasswordLength} characters and no more than 72 UTF-8 bytes.`
      );
      return;
    }

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/recovery/password/reset',
        {
          challengeId,
          role: role.toUpperCase(),
          code,
          newPassword,
          confirmPassword
        }
      );

      if (!response.ok) {
        setError(
          response.status === 400
            ? 'Invalid, expired or exhausted verification code. Request a new code if necessary.'
            : response.status === 429
              ? 'Too many requests. Please try again later.'
              : 'Unable to reset your password.'
        );
        return;
      }

      setCode('');
      setNewPassword('');
      setConfirmPassword('');
      setChallengeId('');
      setStep('success');

    } catch {
      setError('Unable to connect to the server.');
    } finally {
      setLoading(false);
    }
  };

  const backToRecovery = () => {
    setError('');
    setCode('');
    setNewPassword('');
    setConfirmPassword('');
    setChallengeId('');
    setStep('request');
  };

  const handleLogout = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await authPost('/api/auth/logout', {});

      if (response.ok) {
        navigate('/');
      } else {
        setError('Unable to log out.');
      }
    } catch {
      setError('Unable to connect to the server.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="parent-register recovery-page">

      <aside className="parent-sidebar">
        <div className="parent-logo">
          <span className="logo-icon">&#10022;</span>
          <h2>NEXORA</h2>
        </div>

        <p className="sidebar-label">ACCOUNT ACCESS</p>

        <button
          className="logout-button"
          onClick={handleLogout}
          disabled={loading}
        >
          Logout
        </button>
      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>
            {step === 'request' && 'Forgot your password?'}
            {step === 'reset' && 'Create a new password'}
            {step === 'success' && 'Password updated!'}
          </h1>

          <p>
            {step === 'request' &&
              `Recover access to your ${role} account`}

            {step === 'reset' &&
              'Enter the verification code and choose a strong password'}

            {step === 'success' &&
              `You can now sign in to your ${role} portal`}
          </p>
        </header>

        <div className="register-layout">

          <section
            className="register-card"
            style={{ paddingBottom: '30px' }}
          >

            {step === 'request' && (
              <>
                <h2>Reset your password</h2>

                <form onSubmit={requestCode}>

                  <label htmlFor="identifier">
                    Username or email address
                  </label>

                  <input
                    id="identifier"
                    value={identifier}
                    onChange={(e) => setIdentifier(e.target.value)}
                    placeholder="Enter username / email"
                    autoComplete="username"
                    required
                  />

                  <p>
                    We'll send a verification code if an
                    eligible account exists.
                  </p>

                  <button
                    className="create-button"
                    disabled={loading}
                    type="submit"
                  >
                    {loading
                      ? 'Please wait...'
                      : 'Send recovery code'}
                  </button>

                  <p className="signin-text">
                    <Link to={loginPath}>
                      &#8592; Back to {title} Login
                    </Link>
                  </p>

                </form>
              </>
            )}

            {step === 'reset' && (
              <>
                <h2>Verify your identity</h2>

                <p>
                  Enter the code sent to your verified recovery email.
                  You have up to 3 verification attempts.
                </p>

                <form onSubmit={resetPassword}>

                  <label htmlFor="code">
                    Verification code
                  </label>

                  <input
                    id="code"
                    value={code}
                    onChange={(e) => setCode(e.target.value)}
                    placeholder="6-digit verification code"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    maxLength={6}
                    pattern="[0-9]{6}"
                    required
                  />

                  <label htmlFor="newPassword">
                    New password
                  </label>

                  <input
                    id="newPassword"
                    type="password"
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Enter new password"
                    autoComplete="new-password"
                    minLength={minPasswordLength}
                    required
                  />

                  <label htmlFor="confirmPassword">
                    Confirm new password
                  </label>

                  <input
                    id="confirmPassword"
                    type="password"
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="Re-enter new password"
                    autoComplete="new-password"
                    required
                  />

                  <button
                    className="create-button"
                    type="submit"
                    disabled={loading}
                  >
                    {loading ? 'Resetting...' : 'Reset password'}
                  </button>

                  <button
                    type="button"
                    onClick={backToRecovery}
                    disabled={loading}
                    style={{ marginTop: '20px' }}
                  >
                    &#8592; Back to recovery
                  </button>

                </form>
              </>
            )}

            {step === 'success' && (
              <>
                <div
                  style={{
                    fontSize: '48px',
                    color: '#169b76'
                  }}
                  aria-hidden="true"
                >
                  &#10004;
                </div>

                <h2>Your password has been reset.</h2>

                <p>
                  For security, sign in again with your new password.
                </p>

                <button
                  className="create-button"
                  onClick={() => navigate(loginPath)}
                >
                  Return to {title} Login &#8594;
                </button>
              </>
            )}

            {error && (
              <p role="alert" style={{ color: '#bc3156' }}>
                {error}
              </p>
            )}

          </section>

          <section className="parent-info-card">
            <h2>{title} Account Recovery</h2>
            <p>
              Securely recover access to your NEXORA account.
            </p>
          </section>

        </div>

      </main>

    </div>
  );
}
