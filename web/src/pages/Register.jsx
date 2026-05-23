import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';

export default function Register() {
  const { register } = useAuth();
  const nav = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setErr('');
    try {
      await register(email, password, fullName);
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
          <h2 className="headline">Care, on your terms.</h2>
          <p className="sub">
            Join thousands of patients booking the right doctor at the right time —
            in the time it takes to send a text.
          </p>
          <div className="auth-features">
            <div className="auth-feature"><span className="check">✓</span><span>Browse open slots from verified specialists</span></div>
            <div className="auth-feature"><span className="check">✓</span><span>Get your appointment confirmed automatically</span></div>
            <div className="auth-feature"><span className="check">✓</span><span>Your history, always one tap away</span></div>
          </div>
        </div>
        <div className="auth-foot">© CareBook · Trusted by patients across the region.</div>
      </aside>

      <section className="auth-form-wrap">
        <div className="auth-form">
          <h1>Create your account</h1>
          <p className="lead">It only takes a minute. No credit card required.</p>
          <form onSubmit={submit}>
            <label>Full name</label>
            <input placeholder="Jane Doe" value={fullName} onChange={e => setFullName(e.target.value)} required />
            <label>Email</label>
            <input type="email" placeholder="you@example.com" value={email} onChange={e => setEmail(e.target.value)} required />
            <label>Password</label>
            <input type="password" placeholder="At least 8 characters" value={password} onChange={e => setPassword(e.target.value)} required minLength={8} />
            <button disabled={busy} style={{ width: '100%', marginTop: 6 }}>
              {busy ? 'Creating…' : 'Create my account'}
            </button>
          </form>
          {err && <p style={{ color: '#dc2626', marginTop: 12, fontSize: 13 }}>{err}</p>}
          <p className="muted" style={{ marginTop: 20 }}>
            Already have an account? <Link to="/login">Sign in →</Link>
          </p>
        </div>
      </section>
    </div>
  );
}
