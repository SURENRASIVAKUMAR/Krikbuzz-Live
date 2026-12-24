import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Activity, Bot, MessageSquare, Radio, Target } from 'lucide-react';
import { fetchBallsSince, fetchMatchDetail } from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import ScorecardTable from '../components/ScorecardTable';
import BallSequenceStrip from '../components/BallSequenceStrip';
import PageVisualBanner from '../components/PageVisualBanner';
import TeamBadge from '../components/TeamBadge';
import Skeleton, { ArenaLoader } from '../components/Skeleton';
import { getApiErrorMessage } from '../services/api';

export default function MatchCentrePage() {
  const { id = 'demo' } = useParams();
  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [selectedInnings, setSelectedInnings] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([fetchMatchDetail(id), fetchBallsSince(id, 0)])
      .then(([detail, ballList]) => {
        if (!active) return;
        setMatch(detail);
        setBalls(ballList);
        setSelectedInnings(detail.currentInningsNumber || 1);
      })
      .catch((err) => {
        if (active) setError(getApiErrorMessage(err, 'Match not found'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id]);

  const highestSeq = useMemo(
    () => (balls.length > 0 ? balls[balls.length - 1].seq : 0),
    [balls]
  );

  const handleBall = useCallback(
    (ballMsg) => {
      setBalls((prev) => {
        if (prev.some((b) => b.seq === ballMsg.seq)) return prev;
        return [...prev, ballMsg].sort((a, b) => a.seq - b.seq);
      });
      fetchMatchDetail(id).then(setMatch).catch(() => {});
    },
    [id]
  );

  useMatchWebSocket({
    matchId: id,
    initialSeq: highestSeq,
    enabled: !loading && match?.status === 'LIVE',
    onBall: handleBall,
  });

  if (loading) {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <ArenaLoader label="Loading official innings scorecard & partnerships..." />
        <Skeleton height={280} />
      </div>
    );
  }

  if (error || !match) {
    return <div className="alert-error">{error || 'Match not found'}</div>;
  }

  const inningsObj =
    match.innings?.find((i) => i.inningsNumber === selectedInnings) || match.innings?.[0];

  return (
    <div>
      {/* Panoramic Match Centre Banner */}
      <PageVisualBanner
        image="/images/signup-bg.jpg"
        alt="Golden-hour panoramic stadium view"
        accent="sky"
        eyebrow="Official Match Centre"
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
          ...(match.resultSummary ? [{ className: 'badge-amber', content: match.resultSummary }] : []),
        ]}
        actions={
          <>
            <Link to={`/match/${id}/commentary`} className="btn btn-secondary btn-sm">
              <Radio size={14} /> Commentary
            </Link>
            <Link to={`/match/${id}/stats`} className="btn btn-secondary btn-sm">
              <Activity size={14} /> Analytics
            </Link>
            <Link to={`/match/${id}/summary`} className="btn btn-secondary btn-sm">
              <Bot size={14} /> AI Summary
            </Link>
            <Link to="/predictions" className="btn btn-orange btn-sm">
              <Target size={14} /> Predict
            </Link>
          </>
        }
      />

      {/* Team Lineup & Innings Switcher Bar */}
      <div className="card card-emerald" style={{ marginBottom: 20 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <TeamBadge team={match.teamA} size={40} />
            <span style={{ fontWeight: 700 }}>{match.teamA?.flagEmoji} {match.teamA?.name}</span>
            <span className="badge badge-muted">VS</span>
            <TeamBadge team={match.teamB} size={40} />
            <span style={{ fontWeight: 700 }}>{match.teamB?.flagEmoji} {match.teamB?.name}</span>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {(match.innings || []).map((inn) => (
              <button
                key={inn.inningsNumber}
                type="button"
                className={`btn btn-sm ${selectedInnings === inn.inningsNumber ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setSelectedInnings(inn.inningsNumber)}
              >
                Inn {inn.inningsNumber}: {inn.battingTeam?.shortName}{' '}
                <span className="mono">
                  {inn.totalRuns}/{inn.wickets} ({inn.oversDisplay})
                </span>
              </button>
            ))}
          </div>
        </div>
      </div>

      {balls.length > 0 && (
        <div className="card" style={{ marginBottom: 18 }}>
          <div className="eyebrow" style={{ marginBottom: 8 }}>Recent Sequence</div>
          <BallSequenceStrip balls={balls} maxItems={18} />
        </div>
      )}

      <ScorecardTable innings={inningsObj} />

      <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 18 }}>
        <Link to="/chat" className="btn btn-secondary">
          <MessageSquare size={15} /> Join Match Discussion
        </Link>
      </div>
    </div>
  );
}
