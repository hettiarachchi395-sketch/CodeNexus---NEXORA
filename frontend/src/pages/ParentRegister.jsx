import { Link } from 'react-router-dom';
import { authPost } from '../app/authApi.js';
import './ParentRegister.css';
import { useState } from 'react';
import PasswordField from '../components/PasswordField.jsx';
function ParentRegister() {
const [confirmPassword, setConfirmPassword] = useState('');
    const [formData, setFormData] = useState({
  parentName: '',
  username: '',
  password: '',
  childName: ''
});
const handleChange = (e) => {
  setFormData({
    ...formData,
    [e.target.name]: e.target.value
  });
};
const handleSubmit = async (e) => {
  e.preventDefault();
  if (formData.password !== confirmPassword) {
  alert('Passwords do not match.');
  return;
}

  try {
    const response = await authPost(
  '/api/auth/register/parent',
  formData
);

    if (response.ok) {
      alert('Parent account created successfully!');

      setFormData({
        parentName: '',
        username: '',
        password: '',
        childName: ''
      });
    } else if (response.status === 409) {
      alert('Username already exists.');
    } else if (response.status === 400) {
      alert('Check your registration details. Password must contain at least 8 characters.');
    } else {
      alert('Registration failed. Please try again.');
    }

  } catch (error) {
    alert('Unable to connect to the server.');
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

        <button className="logout-button" type="button">
          ↪ Logout
        </button>
      </aside>

      <main className="register-content">

        <header className="register-header">
          <h1>Parent Register</h1>
          <p>Create your secure parent account</p>
        </header>

        <div className="register-layout">

          <section className="register-card">
            <h2>Complete registration</h2>

            <form onSubmit={handleSubmit}>

              <label htmlFor="parent-name">
                Parent full name
              </label>
              <input
  id="parent-name"
  type="text"
  name="parentName"
  value={formData.parentName}
  onChange={handleChange}
  placeholder="Enter your complete name"
  required
/>

              <label htmlFor="username">Username</label>
              <input
  id="username"
  type="text"
  name="username"
  value={formData.username}
  onChange={handleChange}
  placeholder="Choose a username"
  required
/>

              <label htmlFor="password">Password</label>
              <PasswordField
  id="password"

  name="password"
  value={formData.password}
  onChange={handleChange}
  placeholder="Create password"
  minLength={8}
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

              <label htmlFor="child-name">
                Child's full name
              </label>
              <input
  id="child-name"
  type="text"
  name="childName"
  value={formData.childName}
  onChange={handleChange}
  placeholder="Enter child's complete name"
  required
/>

              <p className="signin-text">
                Already have an account?{' '}
                <Link to="/parent/login">
  Sign in
</Link>
              </p>

              <button className="create-button" type="submit">
                Create Parent account →
              </button>

            </form>
          </section>

          <section className="parent-info-card">
            <h2>Parent portal</h2>
            <p>Attendance and grades for linked children</p>

            <span className="portal-note">
              Demo workflow · Role-specific routing
            </span>
          </section>

        </div>
      </main>
    </div>
  );
}

export default ParentRegister;