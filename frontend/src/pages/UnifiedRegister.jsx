import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { GraduationCap, ArrowRight } from 'lucide-react';
import { authPost } from '../app/authApi.js';
import PasswordField from '../components/PasswordField.jsx';
import './UnifiedAuth.css';

export default function UnifiedRegister() {

  const location = useLocation();

  const requestedRole = new URLSearchParams(location.search)
    .get('role')?.toUpperCase();

  const [role, setRole] = useState(
    ['STUDENT', 'PARENT', 'INSTRUCTOR'].includes(requestedRole)
      ? requestedRole
      : 'STUDENT'
  );

  const [fullName, setFullName] = useState('');
  const [username, setUsername] = useState('');
  const [nic, setNic] = useState('');
  const [registrationId, setRegistrationId] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const minPasswordLength = role === 'INSTRUCTOR' ? 15 : 8;

  const validNic = (value) =>
    /^[0-9]{9}[VX]$|^[0-9]{12}$/.test(
      value.trim().toUpperCase()
    );

  const handleRoleChange = (e) => {

    setRole(e.target.value);

    setFullName('');
    setUsername('');
    setNic('');
    setRegistrationId('');
    setPassword('');
    setConfirmPassword('');
    setError('');
    setSuccess('');
  };

  const handleSubmit = async (e) => {

    e.preventDefault();

    if (loading || success) return;

    setError('');

    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    if (
      [...password].length < minPasswordLength ||
      new TextEncoder().encode(password).length > 72
    ) {
      setError(
        `Password must contain at least ${minPasswordLength} characters and no more than 72 UTF-8 bytes.`
      );
      return;
    }

    let endpoint;
    let data;

    // Student Registration

    if (role === 'STUDENT') {

      const normalizedUsername = username.trim().toLowerCase();

      if (
        !fullName.trim() ||
        !/^[a-zA-Z0-9._-]{3,50}$/.test(normalizedUsername)
      ) {

        setError('Enter a valid full name and username.');
        return;
      }

      if (
        /^(adm-|ins-|par-)/.test(normalizedUsername) ||
        validNic(normalizedUsername)
      ) {

        setError('Choose a different username.');
        return;
      }

      if (!validNic(nic)) {

        setError("Enter a valid parent's NIC number.");
        return;
      }

      endpoint = '/api/auth/register/student';

      data = {
        studentName: fullName.trim(),
        username: normalizedUsername,
        password,
        parentNic: nic.trim().toUpperCase()
      };
    }

    // Parent Registration

    else if (role === 'PARENT') {

      if (!fullName.trim() || !validNic(nic)) {

        setError('Enter a valid name and NIC number.');
        return;
      }

      endpoint = '/api/auth/register/parent';

      data = {
        parentName: fullName.trim(),
        nic: nic.trim().toUpperCase(),
        password
      };
    }

    // Instructor Activation

    else if (role === 'INSTRUCTOR') {

      const normalizedId =
        registrationId.trim().toUpperCase();

      if (!/^INS-[A-HJ-NP-Z2-9]{20}$/.test(normalizedId)) {

        setError('Enter a valid company-issued Instructor ID.');
        return;
      }

      endpoint = '/api/auth/register/instructor';

      data = {
        registrationId: normalizedId,
        password
      };
    }

    else {

      setError('Select a valid account role.');
      return;
    }

    setLoading(true);

    try {

      const response = await authPost(endpoint, data);

      if (!response.ok) {

        if (role === 'INSTRUCTOR' &&
            [400, 409].includes(response.status)) {

          setError('Invalid, expired, or already used Instructor ID.');

        } else if (response.status === 409) {

          setError('An account cannot be created with these details.');

        } else {

          setError('Registration failed. Please check your details.');
        }

        return;
      }

      setSuccess(
        role === 'INSTRUCTOR'
          ? 'Instructor account activated successfully!'
          : 'Your account has been created successfully!'
      );

      setFullName('');
      setUsername('');
      setNic('');
      setRegistrationId('');
      setPassword('');
      setConfirmPassword('');

    } catch (error) {

      setError('Unable to connect to the server.');

    } finally {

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

          <h1>Create your account</h1>

          <p>Select your role to get started.</p>

        </header>

        {success ? (

          <p className="nexora-auth-success" role="status">
            {success} You can now sign in.
          </p>

        ) : (

          <form
            className="nexora-auth-form"
            onSubmit={handleSubmit}
          >

            {/* Role Selection */}

            <div className="nexora-auth-field">

              <label htmlFor="role">Account role</label>

              <select
                id="role"
                value={role}
                onChange={handleRoleChange}
                disabled={loading}
              >
                <option value="STUDENT">Student</option>
                <option value="PARENT">Parent</option>
                <option value="INSTRUCTOR">Instructor</option>
              </select>

            </div>

            {/* Student and Parent Name */}

            {role !== 'INSTRUCTOR' && (

              <div className="nexora-auth-field">

                <label htmlFor="fullName">Full name</label>

                <input
                  id="fullName"
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Enter your full name"
                  autoComplete="name"
                  maxLength={100}
                  required
                />

              </div>

            )}

            {/* Student Username */}

            {role === 'STUDENT' && (

              <div className="nexora-auth-field">

                <label htmlFor="username">Username</label>

                <input
                  id="username"
                  type="text"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="Choose your username"
                  autoComplete="username"
                  minLength={3}
                  maxLength={50}
                  required
                />

              </div>

            )}

            {/* Student or Parent NIC */}

            {role !== 'INSTRUCTOR' && (

              <div className="nexora-auth-field">

                <label htmlFor="nic">

                  {role === 'STUDENT'
                    ? "Parent's NIC number"
                    : 'NIC number'}

                </label>

                <input
                  id="nic"
                  type="text"
                  value={nic}
                  onChange={(e) => setNic(e.target.value)}
                  placeholder="Enter NIC number"
                  spellCheck={false}
                  autoComplete={
                    role === 'PARENT' ? 'username' : 'off'
                  }
                  maxLength={12}
                  required
                />

              </div>

            )}

            {/* Instructor Unique ID */}

            {role === 'INSTRUCTOR' && (

              <div className="nexora-auth-field">

                <label htmlFor="registrationId">
                  Company-issued Instructor ID
                </label>

                <input
                  id="registrationId"
                  type="text"
                  value={registrationId}
                  onChange={(e) =>
                    setRegistrationId(e.target.value)
                  }
                  placeholder="Enter your Instructor ID"
                  autoComplete="username"
                  maxLength={24}
                  spellCheck={false}
                  required
                />

              </div>

            )}

            {/* Password */}

            <div className="nexora-auth-field">

              <label htmlFor="password">Password</label>

              <PasswordField
                id="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={`${minPasswordLength}+ characters`}
                autoComplete="new-password"
                minLength={minPasswordLength}
                required
              />

            </div>

            {/* Confirm Password */}

            <div className="nexora-auth-field">

              <label htmlFor="confirmPassword">
                Confirm password
              </label>

              <PasswordField
                id="confirmPassword"
                value={confirmPassword}
                onChange={(e) =>
                  setConfirmPassword(e.target.value)
                }
                placeholder="Retype your password"
                autoComplete="new-password"
                required
              />

            </div>

            {confirmPassword && (

              <p
                aria-live="polite"
                style={{
                  margin: 0,
                  fontSize: '12px',
                  color: password === confirmPassword
                    ? '#169b76'
                    : '#bc3156'
                }}
              >

                {password === confirmPassword
                  ? '✓ Passwords match'
                  : 'Passwords do not match'}

              </p>

            )}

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

              {loading
                ? 'Please wait...'
                : role === 'INSTRUCTOR'
                  ? 'Activate Account'
                  : 'Create Account'}

              <ArrowRight size={18} />

            </button>

          </form>

        )}

        <p className="nexora-auth-footer">

          Already have an account?{' '}

          <Link to={'/login' + location.search}>
            Sign in
          </Link>

        </p>

      </section>

    </main>
  );
}