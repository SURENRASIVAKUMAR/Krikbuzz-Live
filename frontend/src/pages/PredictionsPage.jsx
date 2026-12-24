import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, Flame, Target, Trophy } from 'lucide-react';
import {
  fetchFanPolls,
  fetchMatchDetail,
  fetchMatches,
  fetchMyPredictions,
  submitPrediction,
} from '../services/matchService';
import { useAuth } from '../context/AuthContext';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import { getApiErrorMessage } from '../services/api';
import PageVisualBanner from '../components/PageVisualBanner';
import { LivePollsBoard, StreakBadge } from '../components/LivePollsAndStreak';
import { ArenaLoader } from '../components/Skeleton';

const BUCKETS = [
  { id: '0-5', label: '0 – 5 Runs', desc: 'Tight bowling or key wicket', tag: 'Defensive', accent: 'var(--accent-emerald)' },
  { id: '6-10', label: '6 – 10 Runs', desc: 'Balanced singles & boundary', tag: 'Balanced', accent: 'var(--accent-amber)' },
  { id: '11+', label: '11+ Runs', desc: 'Boundary blitz & sixes', tag: 'Power Over', accent: 'var(--accent-orange)' },
];

function streakMultiplierFor(streak) {
  if (!streak || streak < 2) return 1;
  if (streak >= 7) return 7;
  if (streak >= 5) return 5;
  if (streak >= 3) return 3;
  return 2;
}

export default function PredictionsPage({ matchId: propMatchId }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const [matches, setMatches] = useState([]);
  const matchId = searchParams.get('matchId') || propMatchId || matches[0]?.id || 'demo';

  const { user, isAuthenticated, refreshUser } = useAuth();
  const [match, setMatch] = useState(null);
  const [myPredictions, setMyPredictions] = useState([]);
  const [polls, setPolls] = useState([]);
  const [selectedBucket, setSelectedBucket] = useState('6-10');
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchMatches()
      .then((list) => setMatches(Array.isArray(list) ? list : []))
      .catch(() => {});
  }, []);

  const loadAll = useCallback(async () => {
    try {
      const [detail, pollList] = await Promise.all([
        fetchMatchDetail(matchId),
        fetchFanPolls(matchId).catch(() => []),
      ]);
      setMatch(detail);
      setPolls(Array.isArray(pollList) ? pollList : []);
      if (isAuthenticated) {
        const preds = await fetchMyPredictions(matchId);
        setMyPredictions(preds);
      }
    } catch (err) {
      setError(getApiErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [matchId, isAuthenticated]);

  useEffect(() => {
    setMessage('');
    setError('');
    loadAll();
  }, [loadAll]);

  useMatchWebSocket({
    matchId,
    initialSeq: Math.max(0, (match?.nextSeq || 1) - 1),
    enabled: !loading && Boolean(match),
    onBall: () => {
      loadAll();
    },
    onEvent: (evt) => {
      if (evt?.type === 'prediction_scored') {
        loadAll();
        refreshUser?.();
      } else if (evt?.type === 'poll_update' && evt.poll) {
        setPolls((prev) => prev.map((p) => (p.id === evt.poll.id ? evt.poll : p)));
      } else if (evt?.type === 'polls_refreshed' && Array.isArray(evt.polls)) {
        setPolls(evt.polls);
      }
    },
  });

  if (loading) return <ArenaLoader label="Syncing live over lock window & scoring engine..." />;

  const targetInnings = match?.currentInningsNumber || 1;
  const targetOver = match?.predictionOpenOver || 1;
  const alreadyPredicted = myPredictions.find(
    (p) => p.innings === targetInnings && p.over === targetOver
  );

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setSubmitting(true);
    try {
      await submitPrediction(matchId, {
        innings: targetInnings,
        over: targetOver,
        bucket: selectedBucket,
      });
      setMessage(`Prediction locked: Over ${targetOver} (${selectedBucket} runs)!`);
      await loadAll();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not submit prediction.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <PageVisualBanner
        image="/images/signup-action.jpg"
        alt="Batsman playing an attacking stroke under stadium lights"
        objectPosition="center 22%"
        accent="orange"
        eyebrow="Over Prediction Arena"
        title="Predict Every Upcoming Over"
        subtitle={`${match?.title || 'Live Match'} • Call 0–5, 6–10, or 11+ runs before Over #${targetOver} begins`}
        badges={[
          { className: 'badge-emerald', content: 'Exact +10 pts • Adjacent +3 pts' },
        ]}
        actions={
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
            {matches.length > 0 && (
              <select
                className="select"
                aria-label="Select match for predictions"
                value={matchId}
                onChange={(e) => setSearchParams({ matchId: e.target.value })}
                style={{ width: 'auto', minWidth: 190 }}
              >
                {matches.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.title} ({m.status})
                  </option>
                ))}
              </select>
            )}
            <Link to={`/leaderboard?matchId=${matchId}`} className="btn btn-secondary btn-sm">
              <Trophy size={15} color="var(--accent-orange)" /> View Standings
            </Link>
          </div>
        }
      />

      {/* F7 Streak Multiplier Banner */}
      {isAuthenticated && (
        <div
          className="broadcast-module"
          style={{
            marginBottom: 20,
            padding: '16px 20px',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 14,
            flexWrap: 'wrap',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <span className="broadcast-pill-green">
              <Flame size={12} /> F7 Streak Multiplier
            </span>
            <StreakBadge
              streak={user?.currentPredictionStreak || 0}
              tier={user?.streakTier}
              multiplier={streakMultiplierFor(user?.currentPredictionStreak || 0)}
            />
            <span style={{ fontSize: '0.84rem', color: 'rgba(248, 250, 252, 0.8)' }}>
              Current Streak: <strong className="mono">{user?.currentPredictionStreak || 0}</strong> • Best:{' '}
              <strong className="mono">{user?.bestPredictionStreak || 0}</strong>
            </span>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', fontSize: '0.74rem' }}>
            <span className="streak-pill streak-warm">2x Warm Streak</span>
            <span className="streak-pill streak-fire">3x On Fire</span>
            <span className="streak-pill streak-hot">5x Hot Streak</span>
            <span className="streak-pill streak-master">7x Prediction Master</span>
          </div>
        </div>
      )}

      <div className="dashboard-split">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">
              <Target size={18} color="var(--accent-orange)" />
              Innings {targetInnings} • Over #{targetOver}
            </h2>
            <span className="badge badge-emerald">
              {match?.predictionLocked
                ? `Over #${targetOver} Open (Current Over Live)`
                : 'Open for Picks'}
            </span>
          </div>

          {!isAuthenticated ? (
            <div style={{ padding: 28, textAlign: 'center' }}>
              <p style={{ color: 'var(--text-secondary)', marginBottom: 16 }}>
                Sign in as a Fan to lock in over predictions and climb the global leaderboard.
              </p>
              <Link to="/login" className="btn btn-orange">
                Log In to Predict
              </Link>
            </div>
          ) : alreadyPredicted ? (
            <div className="alert-success" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <CheckCircle2 size={18} />
              <div>
                You predicted <strong>{alreadyPredicted.bucket} runs</strong> for Innings{' '}
                {targetInnings}, Over {targetOver}. Points score automatically when the over ends!
              </div>
            </div>
          ) : (
            <form onSubmit={handleSubmit}>
              {error && <div className="alert-error">{error}</div>}
              {message && <div className="alert-success">{message}</div>}

              <div className="grid-3" style={{ marginBottom: 20 }}>
                {BUCKETS.map((b) => {
                  const selected = selectedBucket === b.id;
                  return (
                    <button
                      key={b.id}
                      type="button"
                      onClick={() => setSelectedBucket(b.id)}
                      className="card card-interactive"
                      style={{
                        textAlign: 'left',
                        cursor: 'pointer',
                        padding: 18,
                        borderWidth: selected ? 2 : 1,
                        borderColor: selected ? b.accent : 'var(--border-subtle)',
                        background: selected ? 'var(--bg-surface-warm)' : 'var(--bg-surface)',
                      }}
                    >
                      <span
                        className="badge"
                        style={{
                          marginBottom: 10,
                          background: selected ? b.accent : 'var(--bg-surface-elevated)',
                          color: selected ? '#FFFFFF' : 'var(--text-muted)',
                        }}
                      >
                        {b.tag}
                      </span>
                      <div className="mono" style={{ fontSize: '1.25rem', fontWeight: 800, marginBottom: 4, color: 'var(--text-primary)' }}>
                        {b.label}
                      </div>
                      <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{b.desc}</div>
                    </button>
                  );
                })}
              </div>

              <button
                type="submit"
                className="btn btn-orange btn-lg"
                disabled={submitting || match?.status !== 'LIVE'}
              >
                {submitting ? 'Locking Prediction...' : `Lock ${selectedBucket} for Over ${targetOver}`}
              </button>
            </form>
          )}
        </div>

        {/* Side Picks Ledger */}
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Your Match Picks</h3>
          </div>
          {!isAuthenticated ? (
            <div style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              Log in to see your prediction history.
            </div>
          ) : myPredictions.length === 0 ? (
            <div style={{ color: 'var(--text-muted)', fontSize: '0.88rem' }}>
              No predictions placed yet for this match.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {myPredictions.map((p) => (
                <div
                  key={p.id}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    padding: '11px 13px',
                    borderRadius: 12,
                    background: 'var(--bg-surface-elevated)',
                    border: '1px solid var(--border-subtle)',
                  }}
                >
                  <div>
                    <div className="mono" style={{ fontWeight: 700, fontSize: '0.88rem' }}>
                      Inn {p.innings} • Over {p.over} ({p.bucket})
                    </div>
                    <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                      {p.status === 'SCORED'
                        ? `Actual: ${p.actualRuns} runs`
                        : 'Awaiting over completion'}
                    </div>
                  </div>
                  <span
                    className={`badge ${
                      p.status !== 'SCORED'
                        ? 'badge-muted'
                        : p.pointsAwarded === 10
                        ? 'badge-emerald'
                        : p.pointsAwarded === 3
                        ? 'badge-orange'
                        : 'badge-muted'
                    }`}
                  >
                    {p.status === 'SCORED' ? `+${p.pointsAwarded} pts` : 'Pending'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* F7 Live Head-to-Head Fan Polls */}
      <LivePollsBoard
        matchId={matchId}
        polls={polls}
        onPollVoted={(updated) =>
          setPolls((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))
        }
      />
    </div>
  );
}
