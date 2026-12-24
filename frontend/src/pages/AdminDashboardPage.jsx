import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Play, PlusCircle, RefreshCw, Settings } from 'lucide-react';
import { fetchMatches, simulateDelivery } from '../services/matchService';
import PageVisualBanner from '../components/PageVisualBanner';
import api, { getApiErrorMessage } from '../services/api';

export default function AdminDashboardPage() {
  const [matches, setMatches] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');
  const [newTitle, setNewTitle] = useState('');
  const [teamA, setTeamA] = useState('IND');
  const [teamB, setTeamB] = useState('ENG');

  const loadAll = () => {
    Promise.all([fetchMatches(), api.get('/api/admin/stats')])
      .then(([matchList, statsRes]) => {
        setMatches(matchList);
        setStats(statsRes.data);
      })
      .catch((err) => setError(getApiErrorMessage(err)))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSimulate = async (matchId, count = 1) => {
    setError('');
    setFeedback('');
    try {
      const res = await simulateDelivery(matchId, { count });
      setFeedback(`Simulated ${res.balls?.length || count} ball(s) for ${matchId}. Status: ${res.matchStatus}`);
      loadAll();
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  const handleResetDemo = async () => {
    setError('');
    setFeedback('');
    try {
      await api.post('/api/admin/matches/demo/reset');
      setFeedback('Demo match reset cleanly to 0/0 while preserving monotonic sequence.');
      loadAll();
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  const handleCreateMatch = async (e) => {
    e.preventDefault();
    setError('');
    setFeedback('');
    try {
      const res = await api.post('/api/admin/matches', {
        title: newTitle,
        teamACode: teamA,
        teamBCode: teamB,
        oversLimit: 20,
      });
      setFeedback(`Created match ${res.data.title} (${res.data.id})`);
      setNewTitle('');
      loadAll();
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  return (
    <div>
      <PageVisualBanner
        image="/images/login-arena.jpg"
        alt="Stadium pitch stumps under night floodlights"
        objectPosition="center 62%"
        accent="crimson"
        eyebrow="Admin Control Suite"
        title="Broadcast Operations Console"
        subtitle="Control continuous match simulation, inspect MySQL telemetry, and launch new live series."
        badges={[{ className: 'badge-orange', content: 'Admin Access' }]}
        actions={
          <Link to="/admin/matches" className="btn btn-secondary btn-sm">
            <Settings size={15} /> Match Management
          </Link>
        }
      />

      {stats && (
        <div className="grid-4" style={{ marginBottom: 22 }}>
          <div className="card">
            <div className="eyebrow">Registered Users</div>
            <div className="mono" style={{ fontSize: '1.65rem', fontWeight: 800, marginTop: 4 }}>{stats.totalUsers}</div>
          </div>
          <div className="card card-emerald">
            <div className="eyebrow">Persisted Balls</div>
            <div className="mono" style={{ fontSize: '1.65rem', fontWeight: 800, color: 'var(--accent-emerald)', marginTop: 4 }}>{stats.totalBalls}</div>
          </div>
          <div className="card card-orange">
            <div className="eyebrow" style={{ color: 'var(--accent-orange)' }}>Predictions &amp; Chat</div>
            <div className="mono" style={{ fontSize: '1.65rem', fontWeight: 800, marginTop: 4 }}>{stats.totalPredictions} / {stats.totalChatMessages}</div>
          </div>
          <div className="card">
            <div className="eyebrow">Gemini AI Mode</div>
            <div style={{ marginTop: 8 }}>
              <span className={`badge ${stats.geminiConfigured ? 'badge-emerald' : 'badge-amber'}`}>
                {stats.geminiConfigured ? 'Live Gemini API' : 'Verified Fallback'}
              </span>
            </div>
          </div>
        </div>
      )}

      {error && <div className="alert-error">{error}</div>}
      {feedback && <div className="alert-success">{feedback}</div>}

      <div className="card" style={{ marginBottom: 22 }}>
        <div className="card-header">
          <h2 className="card-title">
            <PlusCircle size={17} color="var(--accent-emerald)" /> Launch New Live Match
          </h2>
        </div>
        <form onSubmit={handleCreateMatch} style={{ display: 'flex', flexWrap: 'wrap', gap: 10, alignItems: 'flex-end' }}>
          <div style={{ flex: '1 1 240px' }}>
            <label className="field-label" htmlFor="new-match-title">Match Title</label>
            <input
              id="new-match-title"
              className="input"
              placeholder="e.g. India vs England • Super Clash"
              value={newTitle}
              onChange={(e) => setNewTitle(e.target.value)}
              required
            />
          </div>
          <div style={{ width: 120 }}>
            <label className="field-label" htmlFor="new-team-a">Team A</label>
            <select id="new-team-a" className="select" value={teamA} onChange={(e) => setTeamA(e.target.value)}>
              <option value="IND">IND</option>
              <option value="AUS">AUS</option>
              <option value="ENG">ENG</option>
              <option value="SA">SA</option>
            </select>
          </div>
          <div style={{ width: 120 }}>
            <label className="field-label" htmlFor="new-team-b">Team B</label>
            <select id="new-team-b" className="select" value={teamB} onChange={(e) => setTeamB(e.target.value)}>
              <option value="ENG">ENG</option>
              <option value="AUS">AUS</option>
              <option value="IND">IND</option>
              <option value="SA">SA</option>
            </select>
          </div>
          <button type="submit" className="btn btn-primary">Create Match</button>
        </form>
      </div>

      <div className="grid-3">
        {!loading &&
          matches.map((m) => (
            <div key={m.id} className="card card-interactive">
              <div className="card-header">
                <span className={`badge ${m.status === 'LIVE' ? 'badge-live' : 'badge-muted'}`}>
                  {m.status === 'LIVE' && <span className="live-dot" />}
                  {m.status}
                </span>
                <span className="mono" style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                  nextSeq #{m.nextSeq}
                </span>
              </div>
              <h3 style={{ margin: '0 0 6px', fontSize: '1.02rem' }}>{m.title}</h3>
              <p style={{ margin: '0 0 14px', fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                {m.innings1Score || '0/0'} ({m.innings1Overs || '0.0'})
              </p>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => handleSimulate(m.id, 1)}
                >
                  <Play size={13} /> +1 Ball
                </button>
                <button
                  type="button"
                  className="btn btn-orange btn-sm"
                  onClick={() => handleSimulate(m.id, 6)}
                >
                  +6 Balls (Over)
                </button>
                {m.id === 'demo' && (
                  <button type="button" className="btn btn-danger btn-sm" onClick={handleResetDemo}>
                    <RefreshCw size={13} /> Reset
                  </button>
                )}
              </div>
            </div>
          ))}
      </div>
    </div>
  );
}
