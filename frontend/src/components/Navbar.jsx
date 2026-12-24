import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Activity,
  Bell,
  Bot,
  LogOut,
  Menu,
  Moon,
  Shield,
  Sun,
  User,
  X,
} from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

const NAV_ITEMS = [
  { to: '/', label: 'Home' },
  { to: '/live', label: 'Live' },
  { to: '/match/demo', label: 'Match Centre' },
  { to: '/predictions', label: 'Predictions' },
  { to: '/leaderboard', label: 'Leaderboard' },
  { to: '/chat', label: 'Fan Chat' },
  { to: '/ask-ai', label: 'Ask AI' },
];

export default function Navbar() {
  const { user, isAuthenticated, isAdmin, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const navigate = useNavigate();

  useEffect(() => {
    if (!notifOpen || !isAuthenticated) return;
    api
      .get('/api/notifications')
      .then((res) => setNotifications(res.data?.notifications || []))
      .catch(() => {});
  }, [notifOpen, isAuthenticated]);

  const handleLogout = () => {
    logout();
    setMobileOpen(false);
    navigate('/');
  };

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to="/" className="brand-link">
          <span className="brand-logo-wrap">
            <img
              src="/images/krikbuzz-logo.png"
              alt="Krikbuzz Live"
              className="brand-logo-img"
            />
          </span>
          <span>
            Krikbuzz <span style={{ color: 'var(--accent-emerald)' }}>Live</span>
          </span>
        </Link>

        <nav className="nav-links desktop-only" aria-label="Primary navigation">
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              {item.to === '/live' && (
                <span
                  style={{
                    display: 'inline-block',
                    width: 6,
                    height: 6,
                    borderRadius: '50%',
                    background: 'var(--accent-red)',
                    marginRight: 6,
                    verticalAlign: 'middle',
                  }}
                />
              )}
              {item.label}
            </NavLink>
          ))}
          {isAdmin && (
            <NavLink
              to="/admin"
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <Shield size={13} style={{ verticalAlign: 'middle', marginRight: 4 }} />
              Admin
            </NavLink>
          )}
        </nav>

        <div className="nav-actions" style={{ position: 'relative' }}>
          {isAuthenticated && (
            <button
              type="button"
              className="icon-btn"
              onClick={() => setNotifOpen((o) => !o)}
              title="Notifications"
              aria-label="Notification centre"
            >
              <Bell size={16} />
            </button>
          )}
          <button
            type="button"
            className="icon-btn"
            onClick={toggleTheme}
            title={`Switch to ${theme === 'light' ? 'dark' : 'light'} mode`}
            aria-label="Toggle color theme"
          >
            {theme === 'light' ? <Moon size={16} /> : <Sun size={16} />}
          </button>

          {isAuthenticated ? (
            <>
              <Link to="/profile" className="btn btn-secondary btn-sm">
                <User size={14} />
                <span>{user?.name?.split(' ')[0] || 'Profile'}</span>
              </Link>
              <button
                type="button"
                className="icon-btn"
                onClick={handleLogout}
                title="Logout"
                aria-label="Logout"
              >
                <LogOut size={15} />
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost btn-sm">
                Log in
              </Link>
              <Link to="/signup" className="btn btn-primary btn-sm">
                Sign up
              </Link>
            </>
          )}

          <button
            type="button"
            className="icon-btn mobile-menu-btn"
            onClick={() => setMobileOpen((o) => !o)}
            aria-label="Toggle menu"
          >
            {mobileOpen ? <X size={18} /> : <Menu size={18} />}
          </button>

          {notifOpen && isAuthenticated && (
            <div
              className="card"
              style={{
                position: 'absolute',
                top: 48,
                right: 0,
                width: 320,
                maxHeight: 360,
                overflowY: 'auto',
                zIndex: 55,
                padding: 14,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                <strong style={{ fontSize: '0.86rem' }}>Match Alerts</strong>
                <button
                  type="button"
                  className="btn-ghost"
                  style={{ border: 'none', cursor: 'pointer' }}
                  onClick={() => setNotifOpen(false)}
                >
                  ×
                </button>
              </div>
              {notifications.length === 0 ? (
                <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>No notifications yet.</div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {notifications.slice(0, 8).map((n) => (
                    <div
                      key={n.id}
                      style={{
                        padding: 9,
                        borderRadius: 8,
                        background: 'var(--bg-surface-elevated)',
                        border: '1px solid var(--border-subtle)',
                        fontSize: '0.8rem',
                      }}
                    >
                      <div style={{ fontWeight: 700, color: 'var(--text-primary)' }}>{n.title}</div>
                      <div style={{ color: 'var(--text-muted)' }}>{n.message}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {mobileOpen && (
        <div className="mobile-drawer">
          {NAV_ITEMS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              {item.label}
            </NavLink>
          ))}
          <NavLink
            to="/match/demo/stats"
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
          >
            <Activity size={14} style={{ marginRight: 6 }} /> Match Stats
          </NavLink>
          <NavLink
            to="/match/demo/summary"
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
          >
            <Bot size={14} style={{ marginRight: 6 }} /> AI Innings Summary
          </NavLink>
          {isAdmin && (
            <NavLink
              to="/admin"
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <Shield size={14} style={{ marginRight: 6 }} /> Admin Dashboard
            </NavLink>
          )}
        </div>
      )}
    </header>
  );
}
