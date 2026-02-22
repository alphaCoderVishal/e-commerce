import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { getErrorMessage } from '../utils/error';

export default function RegisterPage() {
  const { register } = useAuth();
  const [form, setForm] = useState({ email: '', password: '', role: 'USER' });
  const [status, setStatus] = useState({ type: '', message: '' });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const navigate = useNavigate();

  async function handleSubmit(event) {
    event.preventDefault();
    setStatus({ type: '', message: '' });
    setIsSubmitting(true);

    try {
      await register(form.email, form.password, form.role);
      navigate('/catalog', { replace: true });
    } catch (error) {
      setStatus({ type: 'error', message: getErrorMessage(error, 'Registration failed') });
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <section className="page auth-page reveal">
      <div className="panel auth-panel">
        <h2>Create Account</h2>
        <p className="muted">Register and start using your e-commerce backend UI.</p>

        <form onSubmit={handleSubmit} className="form-grid">
          <label className="field">
            <span>Email</span>
            <input
              type="email"
              required
              value={form.email}
              onChange={(e) => setForm((prev) => ({ ...prev, email: e.target.value }))}
              placeholder="you@example.com"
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
              placeholder="At least 8 characters"
            />
          </label>

          <label className="field">
            <span>Role</span>
            <select value={form.role} onChange={(e) => setForm((prev) => ({ ...prev, role: e.target.value }))}>
              <option value="USER">USER</option>
              <option value="ADMIN">ADMIN</option>
            </select>
          </label>

          {status.message && <p className={`notice ${status.type}`}>{status.message}</p>}

          <button className="button" disabled={isSubmitting}>
            {isSubmitting ? 'Creating account...' : 'Register'}
          </button>
        </form>

        <p className="muted compact">
          Already registered? <Link to="/login">Log in</Link>
        </p>
      </div>
    </section>
  );
}
