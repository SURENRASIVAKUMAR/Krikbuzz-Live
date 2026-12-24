import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  Activity,
  Bot,
  MessageSquare,
  Play,
  Radio,
  RefreshCw,
  Target,
  Trophy,
  Wifi,
  WifiOff,
} from 'lucide-react';
import {
  fetchBallsSince,
  fetchMatchDetail,
  fetchMatches,
  fetchWinProbability,
  fetchBattingBreakdown,
  simulateDelivery,
} from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import { useAuth } from '../context/AuthContext';
import { useNotifications } from '../context/NotificationContext';
import BallSequenceStrip, { classifyBallChip } from '../components/BallSequenceStrip';
import BroadcastImage from '../components/BroadcastImage';
import Skeleton, { ArenaLoader } from '../components/Skeleton';
import PageVisualBanner from '../components/PageVisualBanner';
import TeamBadge from '../components/TeamBadge';
import WinProbabilityPanel from '../components/WinProbabilityPanel';
import WagonWheelAndPartnership from '../components/WagonWheelAndPartnership';
import { getApiErrorMessage } from '../services/api';

export default function LiveDashboardPage({ matchId: propMatchId = 'demo' }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const matchId = searchParams.get('matchId') || propMatchId;
  const { isAdmin } = useAuth();
  const { pushToast } = useNotifications();

  const [allMatches, setAllMatches] = useState([]);
  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [winProb, setWinProb] = useState(null);
  const [breakdown, setBreakdown] = useState(null);
  const [loading, setLoading] = useState(true);
  const [simulating, setSimulating] = useState(false);
  const [error, setError] = useState('');
  const [scoreAnimKey, setScoreAnimKey] = useState(0);
  const [celebration, setCelebration] = useState(null);

  const loadSnapshot = useCallback(async () => {
    try {
      const [matchList, detail, initialBalls, probData, batData] = await Promise.all([
        fetchMatches().catch(() => []),
        fetchMatchDetail(matchId),
        fetchBallsSince(matchId, 0),
        fetchWinProbability(matchId).catch(() => null),
        fetchBattingBreakdown(matchId).catch(() => null),
      ]);
      setAllMatches(matchList);
      setMatch(detail);
      setBalls(initialBalls);
      setWinProb(probData);
      setBreakdown(batData);
      setError('');
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to load live match data.'));
    } finally {
      setLoading(false);
    }
  }, [matchId]);

  useEffect(() => {
    setLoading(true);
    loadSnapshot();
  }, [loadSnapshot]);

  const highestSeq = useMemo(
    () => (balls.length > 0 ? balls[balls.length - 1].seq : 0),
    [balls]
  );

  const handleIncomingBall = useCallback(
    (ballMsg) => {
      setBalls((prev) => {
        if (prev.some((b) => b.seq === ballMsg.seq)) return prev;
        return [...prev, ballMsg].sort((a, b) => a.seq - b.seq);
      });
      setScoreAnimKey((k) => k + 1);

      if (ballMsg.wicket) {
        setCelebration({
          kind: 'wicket',
          title: `WICKET! ${ballMsg.dismissedPlayer || ballMsg.striker}`,
          subtitle: `${ballMsg.wicketType || 'Out'} b ${ballMsg.bowler} • ${ballMsg.scoreSnapshot}`,
        });
        pushToast(
          `WICKET! ${ballMsg.dismissedPlayer || ballMsg.striker}`,
          `${ballMsg.wicketType || 'Out'} b ${ballMsg.bowler} • ${ballMsg.scoreSnapshot}`,
          'wicket'
        );
      } else if (ballMsg.runsOffBat === 6) {
        setCelebration({
          kind: 'six',
          title: `MAXIMUM SIX! ${ballMsg.striker}`,
          subtitle: `Smashed off ${ballMsg.bowler} • ${ballMsg.scoreSnapshot} (${ballMsg.oversSnapshot} ov)`,
        });
      } else if (ballMsg.runsOffBat === 4) {
        setCelebration({
          kind: 'four',
          title: `CRACKING FOUR! ${ballMsg.striker}`,
          subtitle: `Boundary off ${ballMsg.bowler} • ${ballMsg.scoreSnapshot} (${ballMsg.oversSnapshot} ov)`,
        });
      } else {
        setCelebration(null);
      }

      fetchMatchDetail(matchId)
        .then((detail) => setMatch(detail))
        .catch(() => {});
      fetchBattingBreakdown(matchId)
        .then((batData) => setBreakdown(batData))
        .catch(() => {});
    },
    [matchId, pushToast]
  );

  const handleIncomingEvent = useCallback(
    (evt) => {
      if (evt?.type === 'commentary' && evt.seq) {
        setBalls((prev) =>
          prev.map((b) => (b.seq === evt.seq ? { ...b, commentary: evt.text } : b))
        );
      } else if (evt?.type === 'win_probability') {
        setWinProb((prev) => {
          if (!prev) return prev;
          const nextTimeline = evt.point
            ? [...(prev.timeline || []).filter((p) => p.seq !== evt.point.seq), evt.point]
            : prev.timeline;
          return {
            ...prev,
            teamAWinPct: evt.teamAWinPct,
            teamBWinPct: evt.teamBWinPct,
            momentumScore: evt.momentumScore,
            latestExplanation: evt.explanation,
            latestSource: evt.source,
            timeline: nextTimeline,
          };
        });
      } else if (evt?.type === 'innings_summary') {
        pushToast('Innings Summary Ready', `AI summary generated for Innings ${evt.inningsNumber}`, 'success');
        fetchMatchDetail(matchId).then(setMatch).catch(() => {});
      }
    },
    [matchId, pushToast]
  );

  const { status: wsStatus, lastSeq } = useMatchWebSocket({
    matchId,
    initialSeq: highestSeq,
    enabled: !loading,
    onBall: handleIncomingBall,
    onEvent: handleIncomingEvent,
  });

  const handleAdminSimulate = async () => {
    setSimulating(true);
    try {
      await simulateDelivery(matchId);
      pushToast('Delivery Simulated', 'Manual admin ball triggered.', 'success');
    } catch (err) {
      pushToast('Simulation Failed', getApiErrorMessage(err), 'wicket');
    } finally {
      setSimulating(false);
    }
  };

  if (loading) {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
        <ArenaLoader label="Connecting to Krikbuzz Live broadcast hub..." />
        <Skeleton height={220} />
      </div>
    );
  }

  if (error || !match) {
    return (
      <div className="card">
        <div className="alert-error">{error || 'Match not found'}</div>
        <button type="button" className="btn btn-primary" onClick={loadSnapshot}>
          <RefreshCw size={15} /> Retry
        </button>
      </div>
    );
  }

  const activeInnings =
    match.innings?.find((i) => i.inningsNumber === match.currentInningsNumber) ||
    match.innings?.[0];
  const latestBall = balls[balls.length - 1];
  const crrNum = Number.parseFloat(activeInnings?.runRate || '0') || 0;
  const projectedScore = Math.round(crrNum * match.oversLimit);
  const runsNeeded = activeInnings?.targetRuns
    ? Math.max(0, activeInnings.targetRuns - activeInnings.totalRuns)
    : null;
  const totalBallsLimit = match.oversLimit * 6;
  const ballsBowled = activeInnings?.legalBalls || 0;
  const ballsRemaining = Math.max(0, totalBallsLimit - ballsBowled);
  const progressPct = Math.min(100, Math.round((ballsBowled / Math.max(1, totalBallsLimit)) * 100));

  return (
    <div>
      {/* Broadcast Stadium Header Banner */}
      <PageVisualBanner
        image="/images/hero-stadium.jpg"
        alt="Floodlit international stadium hosting the live fixture"
        accent="emerald"
        eyebrow="Live Broadcast Feed"
        title={match.title}
        subtitle={`${match.venue} • ${match.tossInfo}`}
        badges={[
          {
            className: match.status === 'LIVE' ? 'badge-live' : 'badge-emerald',
            content: (
              <>
                {match.status === 'LIVE' && <span className="live-dot" />}
                {match.status} • {match.format}
              </>
            ),
          },
          {
            className: 'badge-muted',
            style: { background: 'rgba(15, 23, 42, 0.72)', color: '#FFFFFF', border: '1px solid rgba(255,255,255,0.22)' },
            content:
              wsStatus === 'live' ? (
                <>
                  <Wifi size={12} color="#4ADE80" /> Live Stream • seq #{Math.max(lastSeq, highestSeq)}
                </>
              ) : (
                <>
                  <WifiOff size={12} color="#FB923C" /> {wsStatus}
                </>
              ),
          },
        ]}
        actions={
          <>
            {allMatches.length > 0 && (
              <select
                aria-label="Select active fixture"
                className="select"
                style={{
                  width: 'auto',
                  minWidth: 185,
                  padding: '6px 10px',
                  fontSize: '0.8rem',
                  background: 'rgba(7, 20, 38, 0.85)',
                  color: '#F8FAFC',
                  borderColor: 'rgba(255,255,255,0.28)',
                }}
                value={matchId}
                onChange={(e) => setSearchParams({ matchId: e.target.value })}
              >
                {allMatches.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.title} ({m.status})
                  </option>
                ))}
              </select>
            )}
            <Link to={`/match/${matchId}`} className="btn btn-secondary btn-sm">
              Full Scorecard
            </Link>
            <Link to={`/match/${matchId}/stats`} className="btn btn-secondary btn-sm">
              <Activity size={14} /> Match Analytics
            </Link>
            {isAdmin && (
              <button
                type="button"
                className="btn btn-orange btn-sm"
                onClick={handleAdminSimulate}
                disabled={simulating}
              >
                <Play size={14} /> {simulating ? 'Simulating...' : 'Simulate Ball'}
              </button>
            )}
          </>
        }
      />

      {celebration && (
        <div
          key={`${celebration.kind}-${scoreAnimKey}`}
          className={`celebration-banner celebration-${celebration.kind}`}
        >
          <div>
            <div style={{ fontSize: '1.08rem' }}>{celebration.title}</div>
            <div style={{ fontSize: '0.84rem', opacity: 0.94, fontWeight: 600 }}>{celebration.subtitle}</div>
          </div>
          <button
            type="button"
            className="btn btn-sm"
            style={{ background: 'rgba(255,255,255,0.22)', color: 'inherit' }}
            onClick={() => setCelebration(null)}
          >
            Dismiss
          </button>
        </div>
      )}

      {/* Main Broadcast Scoreboard */}
      <section className="card card-emerald" style={{ marginBottom: 22, padding: 0, overflow: 'hidden' }}>
        <div
          style={{
            background: 'var(--bg-surface-elevated)',
            padding: 'clamp(18px, 3vw, 28px)',
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
            gap: 24,
            alignItems: 'center',
          }}
        >
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12 }}>
              <TeamBadge team={activeInnings?.battingTeam || match.teamA} size={46} />
              <div>
                <div style={{ fontWeight: 800, fontSize: '1.15rem' }}>
                  {activeInnings?.battingTeam?.flagEmoji} {activeInnings?.battingTeam?.name || match.teamA?.name}
                </div>
                <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                  Innings {activeInnings?.inningsNumber || 1} vs {activeInnings?.bowlingTeam?.shortName}
                </div>
              </div>
            </div>

            <div
              key={scoreAnimKey}
              className="mono score-pop"
              style={{ fontSize: 'clamp(2.6rem, 4.8vw, 3.6rem)', fontWeight: 800, lineHeight: 1.02 }}
            >
              {activeInnings?.totalRuns ?? 0}/{activeInnings?.wickets ?? 0}
              <span style={{ fontSize: '1.2rem', color: 'var(--text-muted)', marginLeft: 12, fontWeight: 600 }}>
                ({activeInnings?.oversDisplay || '0.0'} / {match.oversLimit} ov)
              </span>
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 14, marginTop: 14, fontSize: '0.88rem', alignItems: 'center' }}>
              <span className="badge badge-emerald mono">
                CRR {activeInnings?.runRate || '0.00'}
              </span>
              {activeInnings?.targetRuns ? (
                <span className="badge badge-orange mono">
                  Target {activeInnings.targetRuns} • {runsNeeded} needed ({ballsRemaining}b)
                </span>
              ) : (
                <span style={{ color: 'var(--text-secondary)', fontWeight: 600 }}>
                  Projected ({match.oversLimit} ov): <strong className="mono" style={{ color: 'var(--accent-orange)' }}>{projectedScore}</strong>
                </span>
              )}
              {match.resultSummary && (
                <span className="badge badge-amber">{match.resultSummary}</span>
              )}
            </div>

            <div style={{ marginTop: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.74rem', color: 'var(--text-muted)', marginBottom: 5, fontWeight: 600 }}>
                <span>INNINGS PROGRESS</span>
                <span className="mono">{progressPct}% ({ballsBowled}/{totalBallsLimit} balls)</span>
              </div>
              <div style={{ height: 6, background: 'var(--border-subtle)', borderRadius: 99, overflow: 'hidden' }}>
                <div style={{ width: `${progressPct}%`, height: '100%', background: 'var(--accent-primary)', transition: 'width 350ms ease' }} />
              </div>
            </div>
          </div>

          {/* Active Crease Players Card */}
          <div
            className="card"
            style={{
              padding: 16,
              display: 'flex',
              flexDirection: 'column',
              gap: 12,
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <BroadcastImage
                  src="/images/player-batter.jpg"
                  alt="Current striker"
                  style={{ width: 40, height: 40, borderRadius: '50%', objectFit: 'cover' }}
                />
                <div>
                  <div style={{ fontWeight: 700, fontSize: '0.94rem' }}>
                    {match.currentStriker?.name || 'Striker TBD'}{' '}
                    <span style={{ color: 'var(--accent-emerald)' }}>*</span>
                  </div>
                  <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                    SR {match.currentStriker?.strikeRate || '0.0'} • {match.currentStriker?.fours || 0}x4, {match.currentStriker?.sixes || 0}x6
                  </div>
                </div>
              </div>
              <span className="mono" style={{ fontWeight: 800, fontSize: '1.08rem' }}>
                {match.currentStriker ? `${match.currentStriker.runs} (${match.currentStriker.balls})` : '0 (0)'}
              </span>
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.88rem', color: 'var(--text-secondary)', paddingLeft: 50 }}>
              <span>{match.currentNonStriker?.name || 'Non-Striker TBD'}</span>
              <span className="mono">
                {match.currentNonStriker ? `${match.currentNonStriker.runs} (${match.currentNonStriker.balls})` : '0 (0)'}
              </span>
            </div>

            <div
              style={{
                borderTop: '1px solid var(--border-subtle)',
                paddingTop: 10,
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: 10,
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <BroadcastImage
                  src="/images/player-bowler.jpg"
                  alt="Current bowler"
                  style={{ width: 36, height: 36, borderRadius: '50%', objectFit: 'cover' }}
                />
                <span style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                  Bowler: <strong style={{ color: 'var(--text-primary)' }}>{match.currentBowler?.name || 'TBD'}</strong>
                </span>
              </div>
              <span className="mono" style={{ fontSize: '0.9rem', fontWeight: 700, color: 'var(--accent-orange)' }}>
                {match.currentBowler
                  ? `${match.currentBowler.wickets}-${match.currentBowler.runsConceded} (${match.currentBowler.overs})`
                  : '0-0 (0.0)'}
              </span>
            </div>
          </div>
        </div>

        <div style={{ padding: '14px 24px', borderTop: '1px solid var(--border-subtle)', background: 'var(--bg-surface)' }}>
          <div className="eyebrow" style={{ marginBottom: 8 }}>Recent Deliveries</div>
          <BallSequenceStrip balls={balls} maxItems={16} />
        </div>
      </section>

      {/* F1 & F4 Live Broadcast Analytics Modules */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 22, marginBottom: 22 }}>
        <WinProbabilityPanel probabilityData={winProb} />
        <WagonWheelAndPartnership breakdown={breakdown} />
      </div>

      {/* Split Panel: Live Ball Feed & Quick Dock */}
      <div className="dashboard-split">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">
              <Radio size={18} color="var(--accent-red)" /> Live Ball-by-Ball Feed
            </h2>
            <Link to={`/match/${matchId}/commentary`} className="btn btn-ghost btn-sm">
              Full Commentary ({balls.length}) →
            </Link>
          </div>

          {latestBall && (
            <div
              key={latestBall.seq}
              className="score-pop"
              style={{
                padding: 16,
                borderRadius: 14,
                background: 'var(--accent-emerald-soft)',
                border: '1px solid var(--border-emerald)',
                marginBottom: 14,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: 6 }}>
                <span className="mono">Over {latestBall.oversSnapshot} • Seq #{latestBall.seq}</span>
                <span className="mono" style={{ fontWeight: 800, color: 'var(--text-primary)' }}>
                  {latestBall.scoreSnapshot}
                </span>
              </div>
              <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>
                {latestBall.bowler} to {latestBall.striker} —{' '}
                <span style={{ color: 'var(--accent-emerald)' }}>{latestBall.shortLabel}</span>
              </div>
              <div style={{ fontSize: '0.88rem', color: 'var(--text-secondary)', marginTop: 4 }}>
                {latestBall.commentary || 'Generating AI commentary...'}
              </div>
            </div>
          )}

          <div style={{ display: 'flex', flexDirection: 'column', gap: 10, maxHeight: 460, overflowY: 'auto' }}>
            {[...balls]
              .reverse()
              .slice(0, 24)
              .map((b) => (
                <div
                  key={b.seq}
                  style={{
                    display: 'grid',
                    gridTemplateColumns: '64px 44px 1fr',
                    gap: 12,
                    alignItems: 'center',
                    padding: '10px 12px',
                    borderRadius: 12,
                    background: 'var(--bg-surface-elevated)',
                    border: '1px solid var(--border-subtle)',
                  }}
                >
                  <div className="mono" style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                    {b.oversSnapshot}
                  </div>
                  <span className={`ball-chip ${classifyBallChip(b)}`}>{b.shortLabel}</span>
                  <div>
                    <div style={{ fontSize: '0.86rem', fontWeight: 700 }}>
                      {b.bowler} to {b.striker}
                    </div>
                    <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                      {b.commentary || `${b.totalBallRuns} run(s) (${b.scoreSnapshot})`}
                    </div>
                  </div>
                </div>
              ))}
            {balls.length === 0 && (
              <div style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
                No balls bowled yet. The demo simulator delivers a ball every 3 seconds.
              </div>
            )}
          </div>
        </div>

        {/* Right Dock */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <div className="card card-orange" style={{ background: 'var(--bg-surface-warm)' }}>
            <div className="card-header">
              <h3 className="card-title">
                <Target size={18} color="var(--accent-orange)" /> Over Prediction Open
              </h3>
            </div>
            <p style={{ margin: '0 0 14px', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
              Predict total runs for Over <strong className="mono">#{match.predictionOpenOver || 1}</strong> (Innings {match.currentInningsNumber}) before the first legal ball!
            </p>
            <Link to="/predictions" className="btn btn-orange" style={{ width: '100%' }}>
              Enter Predictions Arena
            </Link>
          </div>

          <div className="card card-emerald">
            <div className="card-header">
              <h3 className="card-title">
                <Bot size={18} color="var(--accent-emerald)" /> Match Intelligence
              </h3>
            </div>
            <p style={{ margin: '0 0 14px', fontSize: '0.88rem', color: 'var(--text-secondary)' }}>
              Query verified statistics, view innings summaries, or join moderated fan chat.
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <Link to="/ask-ai" className="btn btn-primary" style={{ width: '100%' }}>
                <Bot size={15} /> Ask Match AI
              </Link>
              <Link to={`/match/${matchId}/summary`} className="btn btn-secondary" style={{ width: '100%' }}>
                <Trophy size={15} /> AI Innings Summary
              </Link>
              <Link to="/chat" className="btn btn-ghost" style={{ width: '100%' }}>
                <MessageSquare size={15} /> Open Fan Chat
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
