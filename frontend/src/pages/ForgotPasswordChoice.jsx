import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { GraduationCap, ArrowRight } from 'lucide-react';
import './UnifiedAuth.css';

export default function ForgotPasswordChoice() {

  const navigate = useNavigate();
  const [role, setRole] = useState('student');

  const handleSubmit = (e) => {

    e.preventDefault();

    navigate(`/${role}/forgot-password`);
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

          <h1>Forgot your password?</h1>

          <p>Select your account role to recover your password.</p>

        </header>

        <form
          className="nexora-auth-form"
          onSubmit={handleSubmit}
        >

          <div className="nexora-auth-field">

            <label htmlFor="recoveryRole">
              Account role
            </label>

            <select
              id="recoveryRole"
              value={role}
              onChange={(e) => setRole(e.target.value)}
            >

              <option value="student">Student</option>
              <option value="parent">Parent</option>
              <option value="instructor">Instructor</option>
              <option value="admin">Admin</option>

            </select>

          </div>

          <button
            className="nexora-auth-primary"
            type="submit"
          >

            Continue

            <ArrowRight size={18} />

          </button>

        </form>

        <p className="nexora-auth-footer">

          Remember your password?{' '}

          <Link to="/login">
            Sign in
          </Link>

        </p>

      </section>

    </main>
  );
}