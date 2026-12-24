import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { MessageSquare, Send, ShieldAlert, ShieldCheck } from 'lucide-react';
import { fetchChatHistory, fetchMatchDetail, sendChatMessage } from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import { useAuth } from '../context/AuthContext';
import { getApiErrorMessage } from '../services/api';
import BroadcastImage from '../components/BroadcastImage';
import { ArenaLoader } from '../components/Skeleton';

export default function FanChatPage({ matchId = 'demo' }) {
  const { user, isAuthenticated } = useAuth();
  const [messages, setMessages] = useState([]);
  const [initialSeq, setInitialSeq] = useState(0);
  const [text, setText] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const bottomRef = useRef(null);

  useEffect(() => {
    Promise.all([fetchChatHistory(matchId), fetchMatchDetail(matchId)])
      .then(([msgs, detail]) => {
        setMessages(msgs);
        setInitialSeq(Math.max(0, (detail?.nextSeq || 1) - 1));
      })
      .catch((err) => setError(getApiErrorMessage(err, 'Unable to load chat stream.')))
      .finally(() => setLoading(false));
  }, [matchId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  useMatchWebSocket({
    matchId,
    initialSeq,
    enabled: !loading,
    onEvent: (evt) => {
      if (evt?.type === 'chat' && evt.id) {
        setMessages((prev) => (prev.some((m) => m.id === evt.id) ? prev : [...prev, evt]));
      }
    },
  });

  const handleSend = async (e) => {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed) return;
    setError('');
    setSending(true);
    try {
      const saved = await sendChatMessage(matchId, trimmed);
      setMessages((prev) => (prev.some((m) => m.id === saved.id) ? prev : [...prev, saved]));
      setText('');
    } catch (err) {
      setError(getApiErrorMessage(err, 'Message rejected.'));
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="split-sidebar-layout">
      {/* Left Stadium Lounge Info Card */}
      <aside className="card" style={{ padding: 0, overflow: 'hidden' }}>
        <div style={{ position: 'relative', height: 150 }}>
          <BroadcastImage
            src="/images/hero-stadium.jpg"
            alt="Stadium crowd"
            style={{ width: '100%', height: '100%', objectFit: 'cover' }}
          />
          <div style={{ position: 'absolute', inset: 0, background: 'linear-gradient(180deg, transparent, rgba(17,19,21,0.88))' }} />
          <div style={{ position: 'absolute', bottom: 12, left: 14, right: 14, color: '#FFFFFF' }}>
            <span className="badge badge-live" style={{ marginBottom: 4 }}>
              <span className="live-dot" /> Live Room
            </span>
            <div style={{ fontWeight: 800, fontSize: '1rem' }}>Fan Community Lounge</div>
          </div>
        </div>
        <div style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <span className="badge badge-emerald" style={{ width: 'fit-content' }}>
            <ShieldCheck size={12} /> Gemini Moderation Active
          </span>
          <p style={{ margin: 0, fontSize: '0.85rem', color: 'var(--text-muted)' }}>
            Keep match banter respectful. Abusive language is blocked automatically (HTTP 422), and rate limit is 5 messages / 10 seconds.
          </p>
          <div style={{ fontSize: '0.82rem', color: 'var(--text-secondary)', fontWeight: 600 }}>
            Messages in room: <span className="mono">{messages.length}</span>
          </div>
        </div>
      </aside>

      {/* Right Chat Stream */}
      <div className="card" style={{ display: 'flex', flexDirection: 'column', height: 'min(74vh, 640px)' }}>
        <div className="card-header" style={{ marginBottom: 12 }}>
          <div>
            <span className="eyebrow">Live Crowd Stream</span>
            <h1 className="page-title" style={{ fontSize: '1.4rem' }}>Match Chat ({matchId})</h1>
          </div>
          <span className="badge badge-orange">AI Moderated</span>
        </div>

        <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 12, paddingRight: 4 }}>
          {loading ? (
            <ArenaLoader label="Joining live fan discussion lounge..." />
          ) : messages.length === 0 ? (
            <div style={{ textAlign: 'center', margin: 'auto', color: 'var(--text-muted)' }}>
              <MessageSquare size={28} color="var(--accent-emerald)" style={{ marginBottom: 8 }} />
              <div>No chat messages yet. Start the match conversation!</div>
            </div>
          ) : (
            messages.map((m) => {
              const isOwn = user?.id && m.userId === user.id;
              return (
                <div
                  key={m.id}
                  style={{
                    display: 'flex',
                    alignItems: 'flex-start',
                    gap: 10,
                    alignSelf: isOwn ? 'flex-end' : 'flex-start',
                    maxWidth: '82%',
                  }}
                >
                  {!isOwn && (
                    <span
                      style={{
                        width: 32,
                        height: 32,
                        borderRadius: '50%',
                        background: m.avatarColor || 'var(--accent-emerald)',
                        color: '#FFFFFF',
                        display: 'grid',
                        placeItems: 'center',
                        fontWeight: 800,
                        fontSize: '0.78rem',
                        flexShrink: 0,
                        marginTop: 2,
                      }}
                    >
                      {m.userName?.[0]?.toUpperCase() || 'F'}
                    </span>
                  )}

                  <div
                    style={{
                      padding: '10px 14px',
                      borderRadius: 14,
                      background: isOwn ? 'var(--accent-emerald-soft)' : 'var(--bg-surface-elevated)',
                      border: `1px solid ${isOwn ? 'var(--border-emerald)' : 'var(--border-subtle)'}`,
                    }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, marginBottom: 4 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                        <span style={{ fontWeight: 700, fontSize: '0.84rem', color: isOwn ? 'var(--accent-emerald-deep)' : 'var(--text-primary)' }}>
                          {m.userName}
                        </span>
                        {m.userRole === 'ADMIN' && (
                          <span className="badge badge-orange" style={{ padding: '2px 7px', fontSize: '0.62rem' }}>
                            Admin
                          </span>
                        )}
                      </div>
                      <span className="mono" style={{ fontSize: '0.68rem', color: 'var(--text-muted)' }}>
                        {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
                      </span>
                    </div>
                    <div style={{ fontSize: '0.92rem', color: 'var(--text-primary)' }}>{m.text}</div>
                  </div>
                </div>
              );
            })
          )}
          <div ref={bottomRef} />
        </div>

        <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: 14, marginTop: 12 }}>
          {error && (
            <div className="alert-error" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <ShieldAlert size={16} />
              <span>{error}</span>
            </div>
          )}

          {isAuthenticated ? (
            <form onSubmit={handleSend} style={{ display: 'flex', gap: 10 }}>
              <input
                type="text"
                className="input"
                placeholder="Share your thoughts on the match..."
                value={text}
                onChange={(e) => setText(e.target.value)}
                maxLength={400}
                disabled={sending}
              />
              <button type="submit" className="btn btn-primary" disabled={sending || !text.trim()}>
                <Send size={15} />
                {sending ? 'Checking...' : 'Send'}
              </button>
            </form>
          ) : (
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
              <span style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>
                Log in to post in fan chat.
              </span>
              <Link to="/login" className="btn btn-primary btn-sm">
                Log In
              </Link>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
