import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

export default function Login() {
  const { login } = useAuth();
  const nav = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setErr('');
    try {
      await login(email, password);
      nav('/slots');
    } catch (ex) {
      setErr(ex.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="auth-shell">
      <aside className="auth-marketing">
        <div className="auth-brand">
          <div className="mark">🩺</div>
          <span>CareBook</span>
        </div>
        <div>
          <h2 className="headline">Your next doctor's visit, booked in 30 seconds.</h2>
          <p className="sub">
            Skip the phone tag. Find a specialist, pick a time that works for you,
            and we'll confirm it the moment your provider's calendar updates.
          </p>
          <div className="auth-features">
            <div className="auth-feature"><span className="check">✓</span><span>Real-time slot availability across all our doctors</span></div>
            <div className="auth-feature"><span className="check">✓</span><span>Instant confirmation — usually under 30 seconds</span></div>
            <div className="auth-feature"><span className="check">✓</span><span>Reschedule or cancel anytime, no fees</span></div>
          </div>
        </div>
        <div className="auth-foot">© CareBook · Built with care for patients and providers.</div>
      </aside>

      <section className="auth-form-wrap">
        <div className="auth-form">
          <h1>Welcome back 👋</h1>
          <p className="lead">Sign in to manage your appointments.</p>
          <form onSubmit={submit}>
            <label>Email</label>
            <input type="email" placeholder="you@example.com" value={email} onChange={e => setEmail(e.target.value)} required />
            <label>Password</label>
            <input type="password" placeholder="••••••••" value={password} onChange={e => setPassword(e.target.value)} required />
            <button disabled={busy} style={{ width: '100%', marginTop: 6 }}>
              {busy ? 'Signing in…' : 'Sign in'}
            </button>
          </form>
          {err && <p style={{ color: '#dc2626', marginTop: 12, fontSize: 13 }}>{err}</p>}
          <p className="muted" style={{ marginTop: 20 }}>
            New here? <Link to="/register">Create an account →</Link>
          </p>
        </div>
      </section>
    </div>
  );
}
