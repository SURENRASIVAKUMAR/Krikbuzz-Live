import { useState } from 'react';
import { Bot, Info, Sparkles, TrendingUp } from 'lucide-react';

function CircularProbGauge({ code, name, pct, color, trackTint, isLeading }) {
  const safePct = Math.max(0, Math.min(100, Number(pct) || 0));
  const r = 42;
  const c = 2 * Math.PI * r;
  const dashOffset = c - (safePct / 100) * c;

  return (
    <div className={`wp-gauge-card ${isLeading ? 'leading' : ''}`}>
      <div className="wp-ring-wrap">
        <svg width="106" height="106" viewBox="0 0 106 106" aria-label={`${name} win probability ${safePct}%`}>
          <circle
            cx="53"
            cy="53"
            r={r}
            fill="none"
            stroke={trackTint || 'rgba(255, 255, 255, 0.1)'}
            strokeWidth="7.5"
          />
          <circle
            cx="53"
            cy="53"
            r={r - 7}
            fill="none"
            stroke="rgba(255, 255, 255, 0.08)"
            strokeWidth="1"
            strokeDasharray="2 4"
          />
          <circle
            cx="53"
            cy="53"
            r={r}
            fill="none"
            stroke={color}
            strokeWidth="7.5"
            strokeLinecap="round"
            strokeDasharray={c}
            strokeDashoffset={dashOffset}
            transform="rotate(-90 53 53)"
            style={{
              transition: 'stroke-dashoffset 650ms cubic-bezier(0.22, 1, 0.36, 1)',
              filter: `drop-shadow(0 0 8px ${color}55)`,
            }}
          />
        </svg>
        <div className="wp-ring-center">
          <span className="wp-ring-value mono">{safePct.toFixed(0)}%</span>
          <span className="wp-ring-sub mono" style={{ color }}>{code}</span>
        </div>
      </div>

      <div className="wp-team-name">{name}</div>
      <div className="wp-team-role">
        {isLeading ? 'Ahead on Forecast' : 'Chasing Momentum'}
      </div>
    </div>
  );
}

export default function WinProbabilityPanel({ probabilityData }) {
  const [hoveredPoint, setHoveredPoint] = useState(null);

  if (!probabilityData) return null;

  const {
    teamACode,
    teamAName,
    teamBCode,
    teamBName,
    teamAWinPct,
    teamBWinPct,
    momentumScore,
    latestExplanation,
    latestSource,
    methodologyNote,
    timeline = [],
  } = probabilityData;

  const safeA = Math.max(0, Math.min(100, Number(teamAWinPct) || 50));
  const safeB = Math.max(0, Math.min(100, Number(teamBWinPct) || 50));

  const recentPoints = timeline.slice(-28);
  const w = 540;
  const h = 166;
  const padX = 20;
  const midY = h / 2;

  const coords = recentPoints.map((pt, idx) => {
    const x =
      recentPoints.length <= 1
        ? w / 2
        : padX + (idx / (recentPoints.length - 1)) * (w - padX * 2);
    const y = midY - ((pt.momentumScore || 0) / 100) * (midY - 24);
    return { x, y, pt };
  });

  const pathD = coords
    .map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`)
    .join(' ');

  const areaD =
    coords.length > 0
      ? `${pathD} L ${coords[coords.length - 1].x.toFixed(1)} ${midY} L ${coords[0].x.toFixed(1)} ${midY} Z`
      : '';

  const markerColor = (tag) => {
    if (tag === 'WICKET') return '#FB7185';
    if (tag === 'SIX') return '#F59E0B';
    if (tag === 'FOUR') return '#38BDF8';
    if (tag === 'BIG_OVER') return '#A78BFA';
    return null;
  };

  return (
    <section className="wp-studio" aria-label="AI Win Probability and Momentum Tracker">
      {/* Editorial Stadium Telemetry Header */}
      <div className="wp-hero-strip">
        <img
          src="/images/home-hero-stadium.jpg"
          alt=""
          aria-hidden="true"
          className="wp-hero-bg"
          loading="lazy"
        />
        <div className="wp-hero-scrim" />
        <div className="wp-hero-content">
          <div>
            <div className="wp-kicker">Real-Time Match Forecast &amp; Swing Analytics</div>
            <h2 className="wp-heading">AI Win Probability &amp; Momentum Tracker</h2>
          </div>

          <div className="wp-momentum-badge mono">
            <TrendingUp size={14} color={momentumScore >= 0 ? '#38BDF8' : '#F59E0B'} />
            <span>Momentum {momentumScore >= 0 ? `+${momentumScore}` : momentumScore}</span>
          </div>
        </div>
      </div>

      {/* Head-to-Head Split Bar */}
      <div className="wp-tug-wrap">
        <div className="wp-tug-labels">
          <span className="mono" style={{ color: '#38BDF8', fontWeight: 700 }}>
            {teamAName} ({teamACode}) • {safeA.toFixed(1)}%
          </span>
          <span className="mono" style={{ color: '#F59E0B', fontWeight: 700 }}>
            {safeB.toFixed(1)}% • ({teamBCode}) {teamBName}
          </span>
        </div>
        <div className="wp-tug-track" role="img" aria-label={`${teamACode} ${safeA}% vs ${teamBCode} ${safeB}%`}>
          <div className="wp-tug-fill-a" style={{ width: `${safeA}%` }} />
          <div className="wp-tug-fill-b" style={{ width: `${safeB}%` }} />
        </div>
      </div>

      <div className="wp-main-grid">
        {/* Dual Circular Gauges */}
        <div className="wp-gauges-pair">
          <CircularProbGauge
            code={teamACode}
            name={teamAName}
            pct={safeA}
            color="#38BDF8"
            trackTint="rgba(56, 189, 248, 0.16)"
            isLeading={safeA >= safeB}
          />
          <CircularProbGauge
            code={teamBCode}
            name={teamBName}
            pct={safeB}
            color="#F59E0B"
            trackTint="rgba(245, 158, 11, 0.16)"
            isLeading={safeB > safeA}
          />
        </div>

        {/* Dynamic Momentum Wave Graph */}
        <div className="wp-chart-box">
          <div className="wp-chart-top">
            <span className="wp-chart-title">
              Match Momentum Wave (Last {recentPoints.length} Deliveries)
            </span>
            <span className="wp-chart-legend">
              <span>Above: {teamACode}</span>
              <span>•</span>
              <span>Below: {teamBCode}</span>
            </span>
          </div>

          {coords.length === 0 ? (
            <div className="wp-chart-empty">
              Momentum wave populates on the first delivery.
            </div>
          ) : (
            <svg viewBox={`0 0 ${w} ${h}`} style={{ width: '100%', height: 'auto', display: 'block' }}>
              <defs>
                <linearGradient id="wpMomentumArea" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#38BDF8" stopOpacity="0.34" />
                  <stop offset="50%" stopColor="#38BDF8" stopOpacity="0.06" />
                  <stop offset="100%" stopColor="#F59E0B" stopOpacity="0.32" />
                </linearGradient>
                <linearGradient id="wpLineStroke" x1="0" y1="0" x2="1" y2="0">
                  <stop offset="0%" stopColor="#60A5FA" />
                  <stop offset="55%" stopColor="#38BDF8" />
                  <stop offset="100%" stopColor="#FBBF24" />
                </linearGradient>
              </defs>

              <line x1={padX} y1={midY} x2={w - padX} y2={midY} stroke="rgba(226,232,240,0.18)" strokeDasharray="4 4" />
              {areaD && <path d={areaD} fill="url(#wpMomentumArea)" />}
              {pathD && (
                <path
                  d={pathD}
                  fill="none"
                  stroke="url(#wpLineStroke)"
                  strokeWidth="2.8"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              )}

              {coords.map(({ x, y, pt }) => {
                const mc = markerColor(pt.eventTag);
                return (
                  <g
                    key={pt.seq}
                    onMouseEnter={() => setHoveredPoint(pt)}
                    onMouseLeave={() => setHoveredPoint(null)}
                    style={{ cursor: 'pointer' }}
                  >
                    <circle cx={x} cy={y} r={mc ? 5.5 : 3.2} fill={mc || '#38BDF8'} stroke="#0B1220" strokeWidth="1.6" />
                    {mc && (
                      <text
                        x={x}
                        y={Math.max(13, y - 9)}
                        textAnchor="middle"
                        fill={mc}
                        fontSize="10"
                        fontWeight="700"
                      >
                        {pt.eventTag === 'WICKET' ? 'W' : pt.eventTag === 'SIX' ? '6' : pt.eventTag === 'FOUR' ? '4' : '★'}
                      </text>
                    )}
                  </g>
                );
              })}
            </svg>
          )}

          {hoveredPoint && (
            <div className="wp-hover-bar">
              <strong className="mono" style={{ color: '#38BDF8' }}>
                {hoveredPoint.oversSnapshot} ov • {hoveredPoint.scoreSnapshot}
              </strong>{' '}
              — {teamACode} {hoveredPoint.teamAWinPct}% / {teamBCode} {hoveredPoint.teamBWinPct}%{' '}
              {hoveredPoint.eventTag !== 'NONE' && (
                <span className="wp-event-chip">{hoveredPoint.eventTag}</span>
              )}
            </div>
          )}
        </div>
      </div>

      {/* AI Shift Insight Card */}
      <div className="wp-ai-card">
        <div className="wp-ai-left">
          <div className="wp-ai-thumb-wrap">
            <img
              src="/images/ai-analytics.jpg"
              alt="Cricket match telemetry"
              className="wp-ai-thumb"
              loading="lazy"
            />
            <span className="wp-ai-icon-badge">
              <Bot size={14} color="#0B1220" />
            </span>
          </div>
          <div>
            <div className="wp-ai-kicker">
              <Sparkles size={12} color="#F59E0B" />
              <span>AI Momentum Analysis ({latestSource})</span>
            </div>
            <div className="wp-ai-text">{latestExplanation}</div>
          </div>
        </div>

        <span className="wp-split-pill mono">
          {teamACode} {safeA.toFixed(1)}% • {teamBCode} {safeB.toFixed(1)}%
        </span>
      </div>

      <div className="wp-methodology">
        <Info size={13} color="#38BDF8" style={{ flexShrink: 0 }} />
        <span>{methodologyNote}</span>
      </div>
    </section>
  );
}
