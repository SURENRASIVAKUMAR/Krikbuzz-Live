import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getApiErrorMessage } from '../services/api';
import BroadcastImage from '../components/BroadcastImage';

function GoogleLogoSvg() {
  return (
    <svg width="16" height="16" viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="#4285F4"
        d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z"
      />
      <path
        fill="#34A853"
        d="M12 24c3.3 0 6.08-1.09 8.1-2.96l-3.88-3.05c-1.1.74-2.51 1.18-4.22 1.18-3.25 0-6-2.19-6.98-5.14H1.01v3.14C3.05 21.22 7.21 24 12 24Z"
      />
      <path
        fill="#FBBC05"
        d="M5.02 14.03c-.25-.74-.39-1.53-.39-2.34s.14-1.6.39-2.34V6.21H1.01A11.98 11.98 0 0 0 0 11.69c0 1.93.46 3.76 1.01 5.48l4.01-3.14Z"
      />
      <path
        fill="#EA4335"
        d="M12 4.75c1.8 0 3.41.62 4.68 1.84l3.51-3.51C18.07 1.19 15.29 0 12 0 7.21 0 3.05 2.78 1.01 6.21l4.01 3.14c.98-2.95 3.73-5.14 6.98-5.14Z"
      />
    </svg>
  );
}

function AppleLogoSvg() {
  return (
    <svg width="16" height="16" viewBox="0 0 24 24" fill="#111827" aria-hidden="true">
      <path d="M16.365 1.43c0 1.14-.493 2.27-1.177 3.08-.744.9-1.99 1.57-2.987 1.57-.12 0-.23-.02-.3-.03-.01-.06-.04-.22-.04-.39 0-1.15.572-2.27 1.206-2.98.804-.94 2.142-1.64 3.248-1.68.03.13.05.28.05.43Zm4.565 15.71c-.03.07-.463 1.58-1.518 3.12-.945 1.34-1.94 2.71-3.43 2.71-1.517 0-1.9-.88-3.63-.88-1.698 0-2.302.91-3.67.91-1.377 0-2.332-1.26-3.428-2.8-1.287-1.82-2.323-4.63-2.323-7.28 0-4.28 2.797-6.55 5.552-6.55 1.448 0 2.675.95 3.6.95.865 0 2.222-1.01 3.902-1.01.613 0 2.886.06 4.374 2.19-.13.09-2.383 1.37-2.383 4.19 0 3.26 2.854 4.42 2.955 4.45Z" />
    </svg>
  );
}

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || '/live';

  const [email, setEmail] = useState(() => localStorage.getItem('krikbuzz_remember_email') || '');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(() => Boolean(localStorage.getItem('krikbuzz_remember_email')));
  const [infoMsg, setInfoMsg] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setInfoMsg('');
    setSubmitting(true);
    try {
      await login({ email, password });
      if (rememberMe) {
        localStorage.setItem('krikbuzz_remember_email', email);
      } else {
        localStorage.removeItem('krikbuzz_remember_email');
      }
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to sign in. Check your credentials.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section className="ref-login-page">
      <BroadcastImage
        src="/images/hero-stadium.jpg"
        alt="Aerial view of illuminated cricket stadium"
        className="ref-auth-bg"
        eager
      />
      <div className="ref-login-scrim" />

      <div className="ref-login-container">
        {/* Left Sign-In Form Card */}
        <div className="ref-login-card">
          <div className="ref-login-card-top">
            <span className="ref-eyebrow-mint">MEMBER SIGN IN</span>
            <Link to="/signup" className="ref-link-mint">
              Create account
            </Link>
          </div>

          <h1 className="ref-card-heading">Sign in to Krikbuzz Live</h1>

          {error && <div className="alert-error">{error}</div>}
          {infoMsg && <div className="alert-success">{infoMsg}</div>}

          <form onSubmit={handleSubmit}>
            <div className="ref-field">
              <label className="ref-label" htmlFor="login-email">
                Email address
              </label>
              <div className="ref-input-wrap">
                <span className="ref-input-icon" style={{ color: '#4ADE80' }}>
                  <Mail size={16} />
                </span>
                <input
                  id="login-email"
                  type="email"
                  className="ref-input has-icon"
                  placeholder="rohan@krikbuzz.live"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                  autoComplete="email"
                />
              </div>
            </div>

            <div className="ref-field">
              <label className="ref-label" htmlFor="login-password">
                Password
              </label>
              <div className="ref-input-wrap">
                <span className="ref-input-icon" style={{ color: '#D97706' }}>
                  <Lock size={16} />
                </span>
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  className="ref-input has-icon has-eye"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                  autoComplete="current-password"
                />
                <button
                  type="button"
                  className="ref-eye-btn"
                  onClick={() => setShowPassword((s) => !s)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </div>

            <div className="ref-meta-row">
              <label className="ref-checkbox-label">
                <input
                  type="checkbox"
                  className="ref-checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                />
                <span>Keep me signed in</span>
              </label>
              <button
                type="button"
                className="ref-link-mint"
                style={{ background: 'none', border: 'none', padding: 0, cursor: 'pointer' }}
                onClick={() =>
                  setInfoMsg('Demo fan login: fan@krikbuzz.live / Fan@12345 — or create a new fan account.')
                }
              >
                Forgot password?
              </button>
            </div>

            <button type="submit" className="ref-submit-btn" disabled={submitting}>
              {submitting ? 'Signing In...' : 'Sign In'}
            </button>
          </form>

          <div className="ref-divider">or continue with</div>

          <div className="ref-oauth-grid">
            <button
              type="button"
              className="ref-oauth-btn"
              onClick={() => setInfoMsg('Social sign-in is disabled locally. Use Email & Password (fan@krikbuzz.live / Fan@12345).')}
            >
              <GoogleLogoSvg />
              <span>Google</span>
            </button>
            <button
              type="button"
              className="ref-oauth-btn"
              onClick={() => setInfoMsg('Social sign-in is disabled locally. Use Email & Password (fan@krikbuzz.live / Fan@12345).')}
            >
              <AppleLogoSvg />
              <span>Apple</span>
            </button>
          </div>
        </div>

        {/* Right Brand Wordmark Glass Panel */}
        <div className="ref-brand-card">
          <div className="ref-brand-dot" />
          <div className="ref-brand-wordmark">
            <div style={{ color: '#FFFFFF' }}>KRIKBUZZ</div>
            <div style={{ color: '#86EFAC' }}>LIVE</div>
          </div>
          <div className="ref-brand-bar" />
        </div>
      </div>
    </section>
  );
}
