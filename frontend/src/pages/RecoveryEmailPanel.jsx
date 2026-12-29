
import { useState } from 'react';
import { authPost } from '../app/authApi.js';

export default function RecoveryEmailPanel({
  profile,
  onVerified
}) {

  const [email, setEmail] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [challengeId, setChallengeId] = useState('');
  const [code, setCode] = useState('');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [completed, setCompleted] = useState(false);

  const requestCode = async (e) => {
    e.preventDefault();

    setError('');
    setSuccess('');
    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/recovery/email/request',
        {
          email: email.trim(),
          currentPassword
        }
      );

      if (!response.ok) {
        setError(
          response.status === 429
            ? 'Please wait before requesting another code.'
            : 'Unable to send code. Check your password and email.'
        );
        return;
      }

      const data = await response.json();

      if (!data.challengeId) {
        setError('Unable to start verification.');
        return;
      }

      setChallengeId(data.challengeId);
      setCode('');

      setSuccess('Verification code requested.');

    } catch {
      setError('Unable to connect to the server.');

    } finally {
      setCurrentPassword('');
      setLoading(false);
    }
  };

  const verifyCode = async (e) => {
    e.preventDefault();

    setError('');
    setSuccess('');

    if (!/^[0-9]{6}$/.test(code)) {
      setError('Enter a valid 6-digit code.');
      return;
    }

    setLoading(true);

    try {
      const response = await authPost(
        '/api/auth/recovery/email/verify',
        {
          challengeId,
          code
        }
      );

      if (!response.ok) {
        setError(
          response.status === 429
            ? 'Too many requests. Please try again later.'
            : 'Invalid or expired verification code.'
        );
        return;
      }

      setCode('');
      setChallengeId('');
      setCompleted(true);
      setSuccess('Recovery email verified successfully!');

      try {
        await onVerified();
      } catch {
        setError('Please reload the profile to view the updated status.');
      }

    } catch {
      setError('Unable to connect to the server.');

    } finally {
      setLoading(false);
    }
  };

  const backToEmail = () => {
    setChallengeId('');
    setCode('');
    setError('');
    setSuccess('');
  };

  return (
    <section className="register-card profile-email-card">

      <h2>Account Security</h2>

      {profile.recoveryEmailVerified ? (
        <>
          <label>Recovery email</label>

          <input
            value={profile.recoveryEmail || ''}
            type="email"
            readOnly
          />

          <p role="status" style={{ color: '#169b76' }}>
            &#10004; Email verified
          </p>

          <p>
            You can use this email to recover your account.
          </p>
        </>

      ) : completed ? (
        <p role="status">
          Your verification was completed.
        </p>

      ) : !challengeId ? (
        <>

          <p>
            Add a verified recovery email to reset your password
            if you forget it.
          </p>

          <form onSubmit={requestCode}>

            <label htmlFor="recoveryEmail">
              Recovery email
            </label>

            <input
              id="recoveryEmail"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="Enter your email address"
              autoComplete="email"
              maxLength={254}
              required
              disabled={loading}
            />

            <label htmlFor="currentPassword">
              Current password
            </label>

            <input
              id="currentPassword"
              type="password"
              value={currentPassword}
              onChange={(e) =>
                setCurrentPassword(e.target.value)}
              autoComplete="current-password"
              placeholder="Enter current password"
              required
              disabled={loading}
            />

            <button
              className="create-button"
              type="submit"
              disabled={loading}
            >
              {loading ? 'Please wait...' : 'Send verification code'}
            </button>

          </form>
        </>

      ) : (
        <>

          <p>Enter the verification code for {email}.</p>

          <form onSubmit={verifyCode}>

            <label htmlFor="emailCode">
              Verification code
            </label>

            <input
              id="emailCode"
              value={code}
              onChange={(e) => setCode(e.target.value)}
              placeholder="6-digit verification code"
              inputMode="numeric"
              autoComplete="one-time-code"
              pattern="[0-9]{6}"
              maxLength={6}
              required
              disabled={loading}
            />

            <button
              className="create-button"
              type="submit"
              disabled={loading}
            >
              {loading ? 'Verifying...' : 'Verify email'}
            </button>

            <button
              type="button"
              onClick={backToEmail}
              disabled={loading}
              style={{ marginTop: '15px' }}
            >
              Back
            </button>

          </form>
        </>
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

    </section>
  );
}
