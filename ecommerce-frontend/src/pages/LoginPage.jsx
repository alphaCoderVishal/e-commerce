import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { getErrorMessage } from '../utils/error';

export default function LoginPage() {
  const { login } = useAuth();
  const [form, setForm] = useState({ email: '', password: '' });
  const [status, setStatus] = useState({ type: '', message: '' });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || '/catalog';

  async function handleSubmit(event) {
    event.preventDefault();
    setStatus({ type: '', message: '' });
    setIsSubmitting(true);

    try {
      await login(form.email, form.password);
      navigate(redirectTo, { replace: true });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Login failed') });
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <section className="page auth-page reveal">
      <div className="panel auth-panel">
        <h2>Welcome Back</h2>
        <p className="muted">Log in to manage cart, checkout, and orders.</p>

        <form onSubmit={handleSubmit} className="form-grid">
          <label className="field">
            <span>Email</span>
            <input
              type="email"
              required
              value={form.email}
              onChange={(e) => setForm((prev) => ({ ...prev, email: e.target.value }))}
              placeholder="user@demo.com"
            />
          </label>

          <label className="field">
            <span>Password</span>
            <input
              type="password"
              required
              minLength={8}
              value={form.password}
              onChange={(e) => setForm((prev) => ({ ...prev, password: e.target.value }))}
              placeholder="••••••••"
            />
          </label>

          {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

          <button className="button" disabled={isSubmitting}>
            {isSubmitting ? 'Logging in...' : 'Log In'}
          </button>
        </form>

        <p className="muted compact">
          New here? <Link to="/register">Create an account</Link>
        </p>
        <p className="muted compact">Demo user: user@demo.com / User@12345</p>
      </div>
    </section>
  );
}
