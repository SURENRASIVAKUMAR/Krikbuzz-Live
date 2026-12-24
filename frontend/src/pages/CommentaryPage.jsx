import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Filter, Radio } from 'lucide-react';
import { fetchBallsSince, fetchMatchDetail } from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import { classifyBallChip } from '../components/BallSequenceStrip';
import BroadcastImage from '../components/BroadcastImage';
import { ArenaLoader } from '../components/Skeleton';

export default function CommentaryPage() {
  const { id = 'demo' } = useParams();
  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    Promise.all([fetchMatchDetail(id), fetchBallsSince(id, 0)])
      .then(([detail, list]) => {
        if (!active) return;
        setMatch(detail);
        setBalls(list);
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

  const handleBall = useCallback((ballMsg) => {
    setBalls((prev) => {
      if (prev.some((b) => b.seq === ballMsg.seq)) return prev;
      return [...prev, ballMsg].sort((a, b) => a.seq - b.seq);
    });
  }, []);

  const handleEvent = useCallback((evt) => {
    if (evt?.type === 'commentary' && evt.seq) {
      setBalls((prev) =>
        prev.map((b) => (b.seq === evt.seq ? { ...b, commentary: evt.text } : b))
      );
    }
  }, []);

  useMatchWebSocket({
    matchId: id,
    initialSeq: highestSeq,
    enabled: !loading,
    onBall: handleBall,
    onEvent: handleEvent,
  });

  const filteredBalls = useMemo(() => {
    const ordered = [...balls].reverse();
    if (filter === 'WICKETS') return ordered.filter((b) => b.wicket);
    if (filter === 'BOUNDARIES') return ordered.filter((b) => b.runsOffBat === 4 || b.runsOffBat === 6);
    if (filter === 'EXTRAS') return ordered.filter((b) => b.extraType !== 'NONE');
    return ordered;
  }, [balls, filter]);

  return (
    <div className="split-sidebar-layout">
      {/* Left Sticky Newsroom Sidebar */}
      <aside className="card" style={{ padding: 0, overflow: 'hidden' }}>
        <div style={{ position: 'relative', height: 150 }}>
          <BroadcastImage
            src="/images/login-arena.jpg"
            alt="Cricket stadium pitch"
            style={{ width: '100%', height: '100%', objectFit: 'cover' }}
          />
          <div style={{ position: 'absolute', inset: 0, background: 'linear-gradient(180deg, transparent, rgba(17,19,21,0.85))' }} />
          <div style={{ position: 'absolute', bottom: 12, left: 14, right: 14, color: '#FFFFFF' }}>
            <span className="badge badge-live" style={{ marginBottom: 4 }}>
              <span className="live-dot" /> Commentary Desk
            </span>
            <div style={{ fontWeight: 800, fontSize: '0.96rem' }}>{match?.title || `Match ${id}`}</div>
          </div>
        </div>

        <div style={{ padding: 16 }}>
          <Link to={`/match/${id}`} className="btn btn-secondary btn-sm" style={{ width: '100%', marginBottom: 14 }}>
            <ArrowLeft size={14} /> Back to Scorecard
          </Link>
          <div className="eyebrow" style={{ marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
            <Filter size={12} /> Filter Deliveries
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
            {[
              { key: 'ALL', label: `All Deliveries (${balls.length})` },
              { key: 'BOUNDARIES', label: 'Fours & Sixes' },
              { key: 'WICKETS', label: 'Wickets' },
              { key: 'EXTRAS', label: 'Wides, No-Balls & Byes' },
            ].map((f) => (
              <button
                key={f.key}
                type="button"
                className={`btn btn-sm ${filter === f.key ? 'btn-primary' : 'btn-ghost'}`}
                style={{ justifyContent: 'flex-start' }}
                onClick={() => setFilter(f.key)}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>
      </aside>

      {/* Right Ball-by-Ball Commentary Stream */}
      <div className="card">
        <div className="card-header">
          <div>
            <span className="eyebrow">Live Broadcast Desk</span>
            <h1 className="page-title" style={{ fontSize: '1.5rem' }}>
              Ball-by-Ball Match Commentary
            </h1>
          </div>
          <span className="badge badge-emerald">{filteredBalls.length} deliveries</span>
        </div>

        {loading ? (
          <ArenaLoader label="Fetching live delivery commentary feed..." />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {filteredBalls.map((b) => (
              <div
                key={b.seq}
                className="score-pop"
                style={{
                  display: 'grid',
                  gridTemplateColumns: '74px 46px 1fr auto',
                  gap: 14,
                  alignItems: 'center',
                  padding: '13px 15px',
                  borderRadius: 12,
                  background: 'var(--bg-surface-elevated)',
                  border: '1px solid var(--border-subtle)',
                }}
              >
                <div>
                  <div className="mono" style={{ fontWeight: 700, fontSize: '0.92rem' }}>
                    {b.oversSnapshot}
                  </div>
                  <div className="mono" style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                    Inn {b.inningsNumber} • #{b.seq}
                  </div>
                </div>

                <span className={`ball-chip ${classifyBallChip(b)}`}>{b.shortLabel}</span>

                <div>
                  <div style={{ fontWeight: 700, fontSize: '0.92rem' }}>
                    {b.bowler} to {b.striker}
                  </div>
                  <div style={{ fontSize: '0.86rem', color: 'var(--text-secondary)', marginTop: 2 }}>
                    {b.commentary || `${b.totalBallRuns} run(s) scored.`}
                  </div>
                </div>

                <div className="mono" style={{ fontWeight: 800, color: 'var(--accent-emerald)', fontSize: '0.92rem' }}>
                  {b.scoreSnapshot}
                </div>
              </div>
            ))}

            {filteredBalls.length === 0 && (
              <div style={{ textAlign: 'center', padding: 36, color: 'var(--text-muted)' }}>
                <Radio size={22} style={{ marginBottom: 8 }} />
                <div>No deliveries match the current filter yet.</div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
