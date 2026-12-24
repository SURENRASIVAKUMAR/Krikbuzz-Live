import { useEffect, useState } from 'react';
import { Award, Flame, Save, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import PageVisualBanner from '../components/PageVisualBanner';
import { StreakBadge } from '../components/LivePollsAndStreak';
import api, { getApiErrorMessage } from '../services/api';

function streakMult(streak) {
  if (!streak || streak < 2) return 1;
  if (streak >= 7) return 7;
  if (streak >= 5) return 5;
  if (streak >= 3) return 3;
  return 2;
}

export default function ProfilePage() {
  const { user, updateProfile, refreshUser } = useAuth();
  const [name, setName] = useState(user?.name || '');
  const [favoriteTeam, setFavoriteTeam] = useState(user?.favoriteTeam || 'IND');
  const [predictions, setPredictions] = useState([]);
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    refreshUser?.();
    api
      .get('/api/auth/predictions')
      .then((res) => setPredictions(res.data?.predictions || []))
      .catch(() => {});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const totalPoints = predictions.reduce((sum, p) => sum + (p.pointsAwarded || 0), 0);
  const exactHits = predictions.filter((p) => p.pointsAwarded === 10).length;
  const currentStreak = user?.currentPredictionStreak || 0;
  const bestStreak = user?.bestPredictionStreak || 0;

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setStatusMsg('');
    try {
      await updateProfile({ name, favoriteTeam, avatarColor: user?.avatarColor });
      setStatusMsg('Profile updated.');
    } catch (err) {
      setError(getApiErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <PageVisualBanner
        image="/images/player-batter.jpg"
        alt="Batsman ready at the crease under floodlights"
        objectPosition="center 20%"
        accent="emerald"
        eyebrow="Fan Identity & Career"
        title={user?.name || 'Fan Profile'}
        subtitle={`${user?.email} • Favorite Team: ${favoriteTeam} • Role: ${user?.role}`}
        badges={[
          { className: 'badge-emerald', content: `${totalPoints} Total Pts` },
          { className: 'badge-orange', content: `${exactHits} Exact Hits` },
          { className: 'badge-amber', content: `Streak: ${currentStreak} (Best ${bestStreak})` },
        ]}
      />

      <div className="dashboard-split" style={{ marginBottom: 22 }}>
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">
              <User size={18} color="var(--accent-emerald)" /> Account Details
            </h2>
          </div>

          {error && <div className="alert-error">{error}</div>}
          {statusMsg && <div className="alert-success">{statusMsg}</div>}

          <form onSubmit={handleSave}>
            <div className="field">
              <label className="field-label" htmlFor="prof-name">Display Name</label>
              <input
                id="prof-name"
                className="input"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label className="field-label" htmlFor="prof-team">Favorite Team</label>
              <select
                id="prof-team"
                className="select"
                value={favoriteTeam}
                onChange={(e) => setFavoriteTeam(e.target.value)}
              >
                <option value="IND">India (IND)</option>
                <option value="AUS">Australia (AUS)</option>
                <option value="ENG">England (ENG)</option>
                <option value="SA">South Africa (SA)</option>
              </select>
            </div>

            <button type="submit" className="btn btn-primary" disabled={saving}>
              <Save size={15} /> {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </form>
        </div>

        <div className="card card-orange" style={{ background: 'var(--bg-surface-warm)' }}>
          <div className="card-header">
            <h3 className="card-title">
              <Award size={18} color="var(--accent-orange)" /> Trophy Case &amp; Badges
            </h3>
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 14 }}>
            <span className="badge badge-emerald">Verified Fan</span>
            {predictions.length >= 1 && <span className="badge badge-orange">First Over Pick</span>}
            {exactHits >= 1 && <span className="badge badge-amber">Sharp Predictor</span>}
            {totalPoints >= 20 && <span className="badge badge-emerald">Leaderboard Contender</span>}
            <StreakBadge
              streak={currentStreak}
              tier={user?.streakTier}
              multiplier={streakMult(currentStreak)}
            />
          </div>

          <div
            className="broadcast-module"
            style={{ padding: 14, marginBottom: 14 }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 }}>
              <span className="broadcast-pill-orange">
                <Flame size={12} /> Streak Progression
              </span>
              <span className="mono" style={{ fontSize: '0.82rem', color: '#39FF88' }}>
                Current {currentStreak} • Best {bestStreak}
              </span>
            </div>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
              <span className={`streak-pill ${bestStreak >= 2 ? 'streak-warm' : ''}`} style={{ opacity: bestStreak >= 2 ? 1 : 0.45 }}>
                2x Warm Streak
              </span>
              <span className={`streak-pill ${bestStreak >= 3 ? 'streak-fire' : ''}`} style={{ opacity: bestStreak >= 3 ? 1 : 0.45 }}>
                3x On Fire
              </span>
              <span className={`streak-pill ${bestStreak >= 5 ? 'streak-hot' : ''}`} style={{ opacity: bestStreak >= 5 ? 1 : 0.45 }}>
                5x Hot Streak
              </span>
              <span className={`streak-pill ${bestStreak >= 7 ? 'streak-master' : ''}`} style={{ opacity: bestStreak >= 7 ? 1 : 0.45 }}>
                7x Prediction Master
              </span>
            </div>
          </div>

          <div style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>
            Total Predictions Submitted: <strong className="mono" style={{ color: 'var(--text-primary)' }}>{predictions.length}</strong>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">Prediction History</h3>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Match</th>
                <th>Innings / Over</th>
                <th>Pick</th>
                <th>Actual Runs</th>
                <th>Status</th>
                <th>Points</th>
              </tr>
            </thead>
            <tbody>
              {predictions.map((p) => (
                <tr key={p.id}>
                  <td className="mono">{p.matchId}</td>
                  <td className="mono">Inn {p.innings} • Over {p.over}</td>
                  <td className="mono" style={{ fontWeight: 700 }}>{p.bucket}</td>
                  <td className="mono">{p.actualRuns ?? '—'}</td>
                  <td>
                    <span className={`badge ${p.status === 'SCORED' ? 'badge-emerald' : 'badge-muted'}`}>
                      {p.status}
                    </span>
                  </td>
                  <td className="mono" style={{ fontWeight: 700, color: 'var(--accent-emerald)' }}>
                    {p.pointsAwarded != null ? `+${p.pointsAwarded}` : '—'}
                  </td>
                </tr>
              ))}
              {predictions.length === 0 && (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', padding: 26, color: 'var(--text-muted)' }}>
                    No predictions recorded yet. Visit Predictions Arena to make your first over pick!
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
