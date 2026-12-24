import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Activity, ArrowLeft, BarChart3 } from 'lucide-react';
import {
  fetchBattingBreakdown,
  fetchMatchDetail,
  fetchWinProbability,
} from '../services/matchService';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import PageVisualBanner from '../components/PageVisualBanner';
import TeamBadge from '../components/TeamBadge';
import WinProbabilityPanel from '../components/WinProbabilityPanel';
import WagonWheelAndPartnership from '../components/WagonWheelAndPartnership';
import { ArenaLoader } from '../components/Skeleton';
import { getApiErrorMessage } from '../services/api';

export default function MatchStatsPage() {
  const { id = 'demo' } = useParams();
  const [match, setMatch] = useState(null);
  const [winProb, setWinProb] = useState(null);
  const [breakdown, setBreakdown] = useState(null);
  const [selectedInnings, setSelectedInnings] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setSelectedInnings(null);
  }, [id]);

  const loadStats = useCallback(async (inningsOverride) => {
    try {
      const m = await fetchMatchDetail(id);
      const targetInn = inningsOverride ?? m?.currentInningsNumber ?? 1;
      const [wp, bd] = await Promise.all([
        fetchWinProbability(id).catch(() => null),
        fetchBattingBreakdown(id, targetInn).catch(() => null),
      ]);
      setMatch(m);
      setWinProb(wp);
      setBreakdown(bd);
      setError('');
      if (inningsOverride == null && m?.currentInningsNumber) {
        setSelectedInnings(m.currentInningsNumber);
      }
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to load match statistics.'));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    setLoading(true);
    loadStats(selectedInnings);
  }, [loadStats, selectedInnings]);

  useMatchWebSocket({
    matchId: id,
    initialSeq: Math.max(0, (match?.nextSeq || 1) - 1),
    enabled: !loading && match?.status === 'LIVE',
    onBall: () => {
      Promise.all([
        fetchMatchDetail(id),
        fetchWinProbability(id).catch(() => null),
        fetchBattingBreakdown(id, selectedInnings || match?.currentInningsNumber || 1).catch(() => null),
      ])
        .then(([m, wp, bd]) => {
          setMatch(m);
          if (wp) setWinProb(wp);
          if (bd) setBreakdown(bd);
        })
        .catch(() => {});
    },
    onEvent: (evt) => {
      if (evt?.type === 'win_probability' && evt.point) {
        setWinProb((prev) =>
          prev
            ? {
                ...prev,
                teamAWinPct: evt.teamAWinPct,
                teamBWinPct: evt.teamBWinPct,
                momentumScore: evt.momentumScore,
                latestExplanation: evt.explanation,
                latestSource: evt.source,
                timeline: [...(prev.timeline || []).filter((p) => p.seq !== evt.seq), evt.point],
              }
            : prev
        );
      }
    },
  });

  if (loading) return <ArenaLoader label="Crunching innings metrics & over-by-over graphs..." />;
  if (error || !match) return <div className="alert-error">{error || 'Unable to load match statistics.'}</div>;

  const oversData = match.overRunsChart || [];
  const maxOverRuns = Math.max(12, ...oversData.map((o) => o.runs));
  const totalRunsAll = (match.innings || []).reduce((s, i) => s + i.totalRuns, 0);
  const totalWicketsAll = (match.innings || []).reduce((s, i) => s + i.wickets, 0);
  const totalExtrasAll = (match.innings || []).reduce((s, i) => s + i.extras, 0);

  return (
    <div>
      <PageVisualBanner
        image="/images/ai-analytics.jpg"
        alt="Cricket shot trajectories and analytics stadium visualization"
        accent="sky"
        eyebrow="Match Telemetry Lab"
        title="Match Statistics & Momentum"
        subtitle={`${match.title} • Over-by-over scoring breakdown, extras & run-rate telemetry`}
        badges={[{ className: 'badge-emerald', content: match.status }]}
        actions={
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {(match.innings || []).map((inn) => (
              <button
                key={inn.inningsNumber}
                type="button"
                className={`btn btn-sm ${
                  (selectedInnings || match.currentInningsNumber) === inn.inningsNumber
                    ? 'btn-primary'
                    : 'btn-secondary'
                }`}
                onClick={() => setSelectedInnings(inn.inningsNumber)}
              >
                Inn {inn.inningsNumber} Zones
              </button>
            ))}
            <Link to={`/match/${id}`} className="btn btn-secondary btn-sm">
              <ArrowLeft size={14} /> Back to Match Centre
            </Link>
          </div>
        }
      />

      {/* F1 & F4 Full Analytics Modules */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 22, marginBottom: 22 }}>
        <WinProbabilityPanel probabilityData={winProb} />
        <WagonWheelAndPartnership breakdown={breakdown} />
      </div>

      {/* Top KPI Strip */}
      <div className="grid-4" style={{ marginBottom: 22 }}>
        <div className="card card-emerald">
          <div className="eyebrow">Combined Runs</div>
          <div className="mono" style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 4 }}>{totalRunsAll}</div>
        </div>
        <div className="card card-orange">
          <div className="eyebrow" style={{ color: 'var(--accent-orange)' }}>Total Wickets</div>
          <div className="mono" style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 4 }}>{totalWicketsAll}</div>
        </div>
        <div className="card">
          <div className="eyebrow">Overs Bowled</div>
          <div className="mono" style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 4 }}>{oversData.length}</div>
        </div>
        <div className="card">
          <div className="eyebrow">Total Extras</div>
          <div className="mono" style={{ fontSize: '1.8rem', fontWeight: 800, marginTop: 4 }}>{totalExtrasAll}</div>
        </div>
      </div>

      {/* Innings Comparison */}
      <div className="grid-2" style={{ marginBottom: 22 }}>
        {(match.innings || []).map((inn) => (
          <div key={inn.inningsNumber} className="card">
            <div className="card-header">
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <TeamBadge team={inn.battingTeam} size={36} />
                <h2 className="card-title">
                  {inn.battingTeam?.flagEmoji} {inn.battingTeam?.name} (Inn {inn.inningsNumber})
                </h2>
              </div>
              <span className={`badge ${inn.inningsNumber === 1 ? 'badge-emerald' : 'badge-orange'}`}>
                CRR {inn.runRate}
              </span>
            </div>
            <div className="grid-2" style={{ gap: 12 }}>
              <div className="card" style={{ padding: 14, background: 'var(--bg-surface-elevated)' }}>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Score</div>
                <div className="mono" style={{ fontSize: '1.5rem', fontWeight: 800 }}>
                  {inn.totalRuns}/{inn.wickets}
                </div>
              </div>
              <div className="card" style={{ padding: 14, background: 'var(--bg-surface-elevated)' }}>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Overs</div>
                <div className="mono" style={{ fontSize: '1.5rem', fontWeight: 800 }}>
                  {inn.oversDisplay}
                </div>
              </div>
              <div className="card" style={{ padding: 14, background: 'var(--bg-surface-elevated)' }}>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Extras</div>
                <div className="mono" style={{ fontSize: '1.15rem', fontWeight: 700 }}>
                  {inn.extras}{' '}
                  <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                    (wd {inn.wides}, nb {inn.noBalls})
                  </span>
                </div>
              </div>
              <div className="card" style={{ padding: 14, background: 'var(--bg-surface-elevated)' }}>
                <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>Legal Balls</div>
                <div className="mono" style={{ fontSize: '1.15rem', fontWeight: 700 }}>
                  {inn.legalBalls}
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {/* Over-by-Over Manhattan Chart */}
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            <BarChart3 size={18} color="var(--accent-emerald)" /> Over-by-Over Scoring Timeline
          </h2>
          <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
            <Activity size={13} style={{ verticalAlign: 'middle', marginRight: 4 }} />
            Green: Inn 1 • Orange: Inn 2 • Red: Wicket Over
          </span>
        </div>

        {oversData.length === 0 ? (
          <div style={{ padding: 28, textAlign: 'center', color: 'var(--text-muted)' }}>
            Over breakdown will populate once deliveries are recorded.
          </div>
        ) : (
          <div
            style={{
              display: 'flex',
              alignItems: 'flex-end',
              gap: 12,
              overflowX: 'auto',
              padding: '24px 8px 8px',
              minHeight: 220,
            }}
          >
            {oversData.map((o) => {
              const heightPct = Math.max(14, Math.round((o.runs / maxOverRuns) * 150));
              return (
                <div
                  key={`${o.inningsNumber}-${o.overNumber}`}
                  style={{
                    minWidth: 44,
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    gap: 6,
                  }}
                >
                  <span className="mono" style={{ fontSize: '0.76rem', fontWeight: 700 }}>
                    {o.runs}
                    {o.wickets > 0 && (
                      <span style={{ color: 'var(--accent-red)', marginLeft: 2 }}>•W</span>
                    )}
                  </span>
                  <div
                    style={{
                      width: 26,
                      height: heightPct,
                      borderRadius: '8px 8px 3px 3px',
                      background:
                        o.wickets > 0
                          ? 'var(--accent-live)'
                          : o.inningsNumber === 1
                          ? 'var(--accent-primary)'
                          : 'var(--accent-gold)',
                    }}
                    title={`Inn ${o.inningsNumber}, Over ${o.overNumber}: ${o.runs} runs, ${o.wickets} wicket(s)`}
                  />
                  <span className="mono" style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                    I{o.inningsNumber}.{o.overNumber}
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
