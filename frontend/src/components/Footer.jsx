import { Link } from 'react-router-dom';
import { Bot, Radio, ShieldCheck, Trophy } from 'lucide-react';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="footer-inner">
        <div>
          <div className="brand-link" style={{ marginBottom: 14 }}>
            <span className="brand-logo-wrap">
              <img
                src="/images/krikbuzz-logo.png"
                alt="Krikbuzz Live"
                className="brand-logo-img"
              />
            </span>
            <span>
              Krikbuzz <span style={{ color: 'var(--accent-primary)' }}>Live</span>
            </span>
          </div>
          <p style={{ margin: '0 0 16px', maxWidth: 380, lineHeight: 1.65 }}>
            Real-time international cricket match centre delivering ball-by-ball telemetry,
            locked over predictions, and database-grounded Gemini Match AI.
          </p>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <span className="badge badge-emerald">
              <ShieldCheck size={12} /> Verified Telemetry
            </span>
            <span className="badge badge-muted">WebSocket Live</span>
          </div>
        </div>

        <div>
          <div className="footer-col-title">Broadcast</div>
          <div className="footer-links">
            <Link to="/live" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              <Radio size={13} color="var(--accent-live)" /> Live Match Feed
            </Link>
            <Link to="/match/demo">Full Scorecard</Link>
            <Link to="/match/demo/commentary">Ball-by-Ball Commentary</Link>
            <Link to="/match/demo/stats">Match Analytics</Link>
          </div>
        </div>

        <div>
          <div className="footer-col-title">Fan Arena</div>
          <div className="footer-links">
            <Link to="/predictions" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              <Trophy size={13} color="var(--accent-gold)" /> Over Predictions
            </Link>
            <Link to="/leaderboard">Global Leaderboard</Link>
            <Link to="/chat">Fan Community Chat</Link>
            <Link to="/ask-ai" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              <Bot size={13} color="var(--accent-primary)" /> Ask Match AI
            </Link>
          </div>
        </div>

        <div>
          <div className="footer-col-title">Platform</div>
          <div className="footer-links">
            <Link to="/match/ind-eng-t20-series/summary">AI Innings Summaries</Link>
            <Link to="/profile">Fan Profile &amp; Picks</Link>
            <Link to="/login">Member Sign In</Link>
            <Link to="/signup">Create Account</Link>
          </div>
        </div>
      </div>

      <div className="footer-bottom">
        <span>&copy; {new Date().getFullYear()} Krikbuzz Live. Precision Real-Time Cricket Centre.</span>
        <span className="mono">MySQL + Spring WebSocket + Gemini AI</span>
      </div>
    </footer>
  );
}
