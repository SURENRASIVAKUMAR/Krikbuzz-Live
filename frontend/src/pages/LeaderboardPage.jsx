import { useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Award, Target, Trophy } from 'lucide-react';
import { fetchLeaderboard, fetchMatchDetail, fetchMatches } from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import PageVisualBanner from '../components/PageVisualBanner';
import { StreakBadge } from '../components/LivePollsAndStreak';
import { ArenaLoader } from '../components/Skeleton';

export default function LeaderboardPage({ matchId: propMatchId }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const [matches, setMatches] = useState([]);
  const matchId = searchParams.get('matchId') || propMatchId || matches[0]?.id || 'demo';

  const [rows, setRows] = useState([]);
  const [initialSeq, setInitialSeq] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchMatches()
      .then((list) => setMatches(Array.isArray(list) ? list : []))
      .catch(() => {});
  }, []);

  const loadBoard = useCallback(() => {
    Promise.all([fetchLeaderboard(matchId), fetchMatchDetail(matchId)])
      .then(([board, detail]) => {
        setRows(board);
        setInitialSeq(Math.max(0, (detail?.nextSeq || 1) - 1));
      })
      .finally(() => setLoading(false));
  }, [matchId]);

  useEffect(() => {
    loadBoard();
  }, [loadBoard]);

  useMatchWebSocket({
    matchId,
    initialSeq,
    enabled: !loading,
    onEvent: (evt) => {
      if (evt?.type === 'prediction_scored') loadBoard();
    },
  });

  const topThree = rows.slice(0, 3);

  return (
    <div>
      <PageVisualBanner
        image="/images/mono-trophy-gold.jpg"
        alt="Championship golden cricket trophy"
        accent="amber"
        eyebrow="Championship Standings"
        title="Global Fan Leaderboard"
        subtitle={`Verified over-prediction rankings for match ${matchId} • Updated after every over`}
        actions={
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
            {matches.length > 0 && (
              <select
                className="select"
                aria-label="Select match leaderboard"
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
            <Link to={`/predictions?matchId=${matchId}`} className="btn btn-orange btn-sm">
              <Target size={15} /> Place Prediction
            </Link>
          </div>
        }
      />

      {/* Podium Cards */}
      {!loading && topThree.length > 0 && (
        <div className="grid-3" style={{ marginBottom: 22 }}>
          {topThree.map((r) => (
            <div key={r.userId} className={`card podium-${r.rank} score-pop`}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <span className={`badge ${r.rank === 1 ? 'badge-amber' : r.rank === 2 ? 'badge-emerald' : 'badge-orange'}`}>
                  <Trophy size={12} /> Rank #{r.rank}
                </span>
                <span className="mono" style={{ fontWeight: 800, fontSize: '1.25rem', color: 'var(--accent-emerald)' }}>
                  {r.totalPoints} pts
                </span>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <span
                  style={{
                    width: 42,
                    height: 42,
                    borderRadius: '50%',
                    background: r.avatarColor || 'var(--accent-emerald)',
                    color: '#FFFFFF',
                    display: 'grid',
                    placeItems: 'center',
                    fontWeight: 800,
                  }}
                >
                  {r.fanName?.[0]?.toUpperCase() || 'F'}
                </span>
                <div>
                  <div style={{ fontWeight: 700, fontSize: '1rem' }}>{r.fanName}</div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: 6 }}>
                    {r.correctPredictions} exact • {r.adjacentPredictions} adjacent
                  </div>
                  <StreakBadge
                    streak={r.currentStreak || 0}
                    tier={r.streakTier}
                    multiplier={r.streakMultiplier || 1}
                  />
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {loading ? (
        <ArenaLoader label="Calculating verified fan leaderboard standings..." />
      ) : (
        <div className="card">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Rank</th>
                  <th>Fan</th>
                  <th>Streak</th>
                  <th>Total Points</th>
                  <th>Exact (10pt)</th>
                  <th>Adjacent (3pt)</th>
                  <th>Total Picks</th>
                  <th>Recent History</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.userId}>
                    <td className="mono" style={{ fontWeight: 800, color: r.rank === 1 ? 'var(--accent-amber)' : 'var(--text-primary)' }}>
                      {r.rank === 1 ? <Trophy size={14} color="var(--accent-amber)" style={{ verticalAlign: 'middle', marginRight: 4 }} /> : null}
                      #{r.rank}
                    </td>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                        <span
                          style={{
                            width: 30,
                            height: 30,
                            borderRadius: '50%',
                            background: r.avatarColor || 'var(--accent-emerald)',
                            color: '#FFFFFF',
                            display: 'grid',
                            placeItems: 'center',
                            fontWeight: 800,
                            fontSize: '0.78rem',
                          }}
                        >
                          {r.fanName?.[0]?.toUpperCase() || 'F'}
                        </span>
                        <strong style={{ color: 'var(--text-primary)' }}>{r.fanName}</strong>
                      </div>
                    </td>
                    <td>
                      <StreakBadge
                        streak={r.currentStreak || 0}
                        tier={r.streakTier}
                        multiplier={r.streakMultiplier || 1}
                      />
                      {(!r.currentStreak || r.currentStreak === 0) && (
                        <span className="mono" style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                          Best: {r.bestStreak || 0}
                        </span>
                      )}
                    </td>
                    <td className="mono" style={{ fontWeight: 800, color: 'var(--accent-emerald)', fontSize: '1rem' }}>
                      {r.totalPoints}
                    </td>
                    <td className="mono">{r.correctPredictions}</td>
                    <td className="mono">{r.adjacentPredictions}</td>
                    <td className="mono">{r.totalPredictions}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                        {(r.history || []).slice(0, 4).map((h, i) => (
                          <span key={i} className="badge badge-muted" style={{ fontSize: '0.7rem' }}>
                            O{h.over}:{h.bucket} ({h.pointsAwarded ?? '?'}p)
                          </span>
                        ))}
                      </div>
                    </td>
                  </tr>
                ))}
                {rows.length === 0 && (
                  <tr>
                    <td colSpan={8} style={{ textAlign: 'center', padding: 36, color: 'var(--text-muted)' }}>
                      <Award size={26} color="var(--accent-amber)" style={{ marginBottom: 8 }} />
                      <div>No scored predictions yet. Lock an over prediction to claim #1!</div>
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
