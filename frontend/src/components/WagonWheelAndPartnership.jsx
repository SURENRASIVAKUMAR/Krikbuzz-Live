import { useMemo, useState } from 'react';
import { BarChart2, Disc, Handshake, Info, Zap } from 'lucide-react';

function resolveBatterVisual(name, index) {
  const n = (name || '').toLowerCase();
  if (n.includes('kohli')) return '/images/players/kohli.jpg';
  if (n.includes('dhoni')) return '/images/players/dhoni.jpg';
  if (n.includes('tendulkar')) return '/images/players/tendulkar.jpg';
  if (n.includes('dube')) return '/images/players/dube.jpg';
  return index === 0 ? '/images/player-batter.jpg' : '/images/player-allrounder.jpg';
}

export default function WagonWheelAndPartnership({ breakdown }) {
  const [selectedBatter, setSelectedBatter] = useState('ALL');
  const [hoveredShot, setHoveredShot] = useState(null);
  const [hoveredZone, setHoveredZone] = useState(null);

  const filteredDeliveries = useMemo(() => {
    const all = breakdown?.deliveries || [];
    if (selectedBatter === 'ALL') return all;
    return all.filter((d) => d.striker === selectedBatter);
  }, [breakdown, selectedBatter]);

  if (!breakdown) return null;

  const {
    shotCoordinatesAvailable,
    trackingDisclosure,
    currentPartnership,
    partnerships = [],
    dotBalls = 0,
    ones = 0,
    twos = 0,
    threes = 0,
    fours = 0,
    sixes = 0,
    extrasCount = 0,
    batters = [],
    deliveries = [],
  } = breakdown;

  // Deterministic outcome-category sectors (honest DB-grounded mapping; no fabricated XY coords)
  const zoneSectors = [
    { zone: 'SIX', label: 'Sixes (6)', color: '#FACC15', angleStart: -68, angleEnd: -16, radius: 130 },
    { zone: 'FOUR', label: 'Fours (4)', color: '#FB923C', angleStart: -10, angleEnd: 58, radius: 122 },
    { zone: 'RUNNING', label: '1s–3s Runs', color: '#38BDF8', angleStart: 64, angleEnd: 168, radius: 92 },
    { zone: 'DOT', label: 'Dot Balls', color: '#818CF8', angleStart: 174, angleEnd: 246, radius: 56 },
    { zone: 'EXTRA', label: 'Extras / Wkt', color: '#F43F5E', angleStart: 252, angleEnd: 286, radius: 78 },
  ];

  const zoneCounts = { SIX: 0, FOUR: 0, RUNNING: 0, DOT: 0, EXTRA: 0 };
  const spokes = filteredDeliveries.map((d) => {
    const zKey = d.outcomeZone === 'WICKET' ? 'EXTRA' : (d.outcomeZone || 'DOT');
    const idxInZone = zoneCounts[zKey] || 0;
    zoneCounts[zKey] = idxInZone + 1;

    const sector = zoneSectors.find((s) => s.zone === zKey) || zoneSectors[3];
    const span = sector.angleEnd - sector.angleStart;
    const angleDeg = sector.angleStart + ((idxInZone * 19 + d.seq * 7) % Math.max(10, span));
    const rad = (angleDeg * Math.PI) / 180;
    const len = sector.radius - ((idxInZone % 3) * 6);
    const x2 = 160 + Math.cos(rad) * len;
    const y2 = 160 + Math.sin(rad) * len;
    const color = d.outcomeZone === 'WICKET' ? '#F43F5E' : sector.color;

    return { d, zKey, x2, y2, color };
  });

  const totalFiltered = filteredDeliveries.length;
  const zoneBreakdownRows = zoneSectors.map((sec) => {
    const count = zoneCounts[sec.zone] || 0;
    const pct = totalFiltered > 0 ? Math.round((count / totalFiltered) * 100) : 0;
    return { ...sec, count, pct };
  });

  const b1 = currentPartnership?.batterOne;
  const b2 = currentPartnership?.batterTwo;
  const pRuns = currentPartnership?.runs || 0;
  const pBalls = currentPartnership?.balls || 0;
  const totalBatContribution = Math.max(1, (b1?.runs || 0) + (b2?.runs || 0));
  const b1SharePct = Math.round(((b1?.runs || 0) / totalBatContribution) * 100);

  // Verified telemetry metrics computed from persisted DB deliveries & active partnership
  const standRunRate = pBalls > 0 ? ((pRuns / pBalls) * 6).toFixed(2) : '0.00';
  const standStrikeRate = pBalls > 0 ? ((pRuns / pBalls) * 100).toFixed(1) : '0.0';
  const inningsTotalRuns = deliveries.reduce((sum, d) => sum + (d.totalBallRuns || 0), 0);
  const boundaryRuns = fours * 4 + sixes * 6;
  const boundaryPct = inningsTotalRuns > 0 ? Math.round((boundaryRuns / inningsTotalRuns) * 100) : 0;

  return (
    <section className="ww-studio" aria-label="Wagon Wheel Zones and Partnership Tracker">
      {/* Subtle stadium batter action flare on far left edge */}
      <img
        src="/images/mono-signup-batter.jpg"
        alt=""
        aria-hidden="true"
        className="ww-edge-silhouette"
        loading="lazy"
      />
      <div className="ww-edge-scrim" />

      <div className="ww-shell">
        {/* Clean Header without Feature Label */}
        <div className="ww-header">
          <div>
            <div className="ww-kicker">
              <Disc size={13} color="#FACC15" />
              <span>Shot Outcome Distribution &amp; Live Partnership</span>
            </div>
            <h2 className="ww-heading">Wagon Wheel Zones &amp; Partnership Tracker</h2>
          </div>

          <div className="ww-filter-wrap">
            <label htmlFor="wagon-batter-select" className="ww-filter-label">
              Batter Filter
            </label>
            <select
              id="wagon-batter-select"
              className="ww-filter-select"
              value={selectedBatter}
              onChange={(e) => setSelectedBatter(e.target.value)}
            >
              <option value="ALL">All Innings Batters ({breakdown.totalDeliveries || 0})</option>
              {batters.map((name) => (
                <option key={name} value={name}>
                  {name}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* 3-Zone Reference-Inspired Broadcast Composition */}
        <div className="ww-broadcast-grid">
          {/* Column 1: Aerial Stadium Bowl + Green Turf Wagon Wheel */}
          <div className="ww-stadium-wheel-box">
            <div className="ww-stadium-bowl">
              <img
                src="/images/home-hero-stadium.jpg"
                alt=""
                aria-hidden="true"
                className="ww-bowl-crowd-img"
                loading="lazy"
              />
              <div className="ww-bowl-vignette" />

              <svg viewBox="0 0 320 320" className="ww-wheel-svg" aria-label={shotCoordinatesAvailable ? 'Shot Coordinate Map' : 'Outcome-Zone Ground Map'}>
                <defs>
                  <radialGradient id="wwAerialTurf" cx="50%" cy="50%" r="50%">
                    <stop offset="0%" stopColor="#1E7B3B" />
                    <stop offset="58%" stopColor="#135A2B" />
                    <stop offset="100%" stopColor="#0B3B1B" />
                  </radialGradient>
                </defs>

                {/* Stadium Oval Rim & Concentric Turf Stripes */}
                <circle cx="160" cy="160" r="146" fill="url(#wwAerialTurf)" stroke="#38BDF8" strokeWidth="2" strokeOpacity="0.55" />
                <circle cx="160" cy="160" r="114" fill="none" stroke="rgba(255, 255, 255, 0.08)" strokeWidth="14" />
                <circle cx="160" cy="160" r="134" fill="none" stroke="rgba(248, 250, 252, 0.78)" strokeWidth="1.6" strokeDasharray="5 3" />

                {/* 30-Yard Inner Ring */}
                <ellipse cx="160" cy="160" rx="76" ry="84" fill="none" stroke="rgba(255, 255, 255, 0.42)" strokeWidth="1.2" strokeDasharray="4 4" />

                {/* Central Sandy Pitch Strip & Creases */}
                <rect x="148" y="128" width="24" height="64" rx="3" fill="#DEC18C" stroke="#B6945C" strokeWidth="1" />
                <line x1="144" y1="138" x2="176" y2="138" stroke="#FFFFFF" strokeWidth="1.3" />
                <line x1="144" y1="182" x2="176" y2="182" stroke="#FFFFFF" strokeWidth="1.3" />

                {/* Glowing Shot Spokes from Persisted Balls */}
                {spokes.map(({ d, zKey, x2, y2, color }) => {
                  const active =
                    hoveredShot?.seq === d.seq || (hoveredZone && hoveredZone === zKey);
                  const dimmed = hoveredZone && hoveredZone !== zKey;
                  return (
                    <g
                      key={d.seq}
                      onMouseEnter={() => setHoveredShot(d)}
                      onMouseLeave={() => setHoveredShot(null)}
                      style={{ cursor: 'pointer', opacity: dimmed ? 0.22 : 1, transition: 'opacity 180ms ease' }}
                    >
                      <line
                        x1="160"
                        y1="146"
                        x2={x2}
                        y2={y2}
                        stroke={color}
                        strokeWidth={active ? 3.8 : d.runsOffBat >= 4 || d.wicket ? 2.6 : 1.7}
                        strokeOpacity={active ? 1 : d.runsOffBat >= 4 ? 0.94 : 0.78}
                        strokeLinecap="round"
                      />
                      <circle
                        cx={x2}
                        cy={y2}
                        r={active ? 5.2 : d.runsOffBat >= 4 || d.wicket ? 4 : 2.8}
                        fill={color}
                      />
                    </g>
                  );
                })}

                {/* Striker Crease Anchor */}
                <circle cx="160" cy="146" r="4.6" fill="#FFFFFF" stroke="#2563EB" strokeWidth="2" />
              </svg>
            </div>

            <div className="ww-shot-readout">
              {hoveredShot ? (
                <>
                  <span className="mono" style={{ color: '#FACC15', fontWeight: 700 }}>
                    {hoveredShot.oversSnapshot} ov
                  </span>{' '}
                  • <strong>{hoveredShot.striker}</strong> ({hoveredShot.shortLabel}) vs {hoveredShot.bowler}
                </>
              ) : (
                <span>
                  {shotCoordinatesAvailable ? 'Shot Coordinate Map' : 'Outcome-Zone Ground Map'} •{' '}
                  <strong className="mono">{totalFiltered}</strong> deliveries
                </span>
              )}
            </div>
          </div>

          {/* Column 2: Floating Percentage Breakdown Card */}
          <div className="ww-zone-card">
            <div className="ww-zone-card-title">
              <span>Outcome Zones</span>
              <span className="mono" style={{ color: '#38BDF8' }}>{totalFiltered} balls</span>
            </div>

            <div className="ww-zone-list">
              {zoneBreakdownRows.map((row) => (
                <div
                  key={row.zone}
                  className={`ww-zone-row ${hoveredZone === row.zone ? 'active' : ''}`}
                  onMouseEnter={() => setHoveredZone(row.zone)}
                  onMouseLeave={() => setHoveredZone(null)}
                >
                  <div className="ww-zone-left">
                    <span className="ww-zone-dot" style={{ background: row.color, boxShadow: `0 0 8px ${row.color}` }} />
                    <span className="ww-zone-label">{row.label}</span>
                  </div>
                  <span className="ww-zone-pct mono">{row.pct}%</span>
                </div>
              ))}
            </div>
          </div>

          {/* Column 3: Head-to-Head Partnership Duel Card + 3 Metrics */}
          <div className="ww-partnership-arena">
            {/* Curved Top Connector & Player Portraits */}
            <div className="ww-duel-stage">
              <div className="ww-player-frame left">
                <img
                  src={resolveBatterVisual(b1?.name, 0)}
                  alt={b1?.name || 'Batter 1'}
                  className="ww-player-avatar"
                  loading="lazy"
                />
              </div>

              <div className="ww-handshake-bridge">
                <svg viewBox="0 0 120 44" className="ww-bridge-svg" aria-hidden="true">
                  <path d="M 4 38 Q 32 4 60 22 T 116 38" fill="none" stroke="rgba(96, 165, 250, 0.45)" strokeWidth="1.8" />
                  <path d="M 16 42 Q 60 12 104 42" fill="none" stroke="#F59E0B" strokeWidth="1.8" strokeOpacity="0.72" />
                </svg>
                <div className="ww-handshake-crest">
                  <Handshake size={24} color="#E2E8F0" />
                </div>
              </div>

              <div className="ww-player-frame right">
                <img
                  src={resolveBatterVisual(b2?.name, 1)}
                  alt={b2?.name || 'Batter 2'}
                  className="ww-player-avatar"
                  loading="lazy"
                />
              </div>
            </div>

            {/* Player A / Gold Partnership Pill / Player B */}
            <div className="ww-scores-banner">
              <div className="ww-batter-col">
                <div className="ww-batter-label">{b1?.name || 'Batter A'}</div>
                <div className="ww-batter-num mono">
                  {b1?.runs ?? 0} <span>({b1?.balls ?? 0})</span>
                </div>
              </div>

              <div className="ww-gold-pill">
                <div className="ww-gold-pill-kicker">
                  Partnership #{currentPartnership?.standNumber || 1}
                </div>
                <div className="ww-gold-pill-val mono">
                  {pRuns} <span>({pBalls})</span>
                </div>
              </div>

              <div className="ww-batter-col right">
                <div className="ww-batter-label">{b2?.name || 'Batter B'}</div>
                <div className="ww-batter-num mono">
                  {b2?.runs ?? 0} <span>({b2?.balls ?? 0})</span>
                </div>
              </div>
            </div>

            {/* Glowing Contribution Bar */}
            <div className="ww-duel-bar">
              <div
                className="ww-duel-fill-left"
                style={{ width: `${Math.max(8, Math.min(92, b1SharePct))}%` }}
              />
              <div
                className="ww-duel-fill-right"
                style={{ width: `${Math.max(8, Math.min(92, 100 - b1SharePct))}%` }}
              />
            </div>

            {/* Stand Extras + Wicket Reset Note + Previous Stands */}
            <div className="ww-stand-meta">
              <span>Stand Extras: <strong className="mono">{currentPartnership?.extras ?? 0}</strong></span>
              <span>Resets automatically on wicket fall</span>
            </div>

            {partnerships.length > 1 && (
              <div className="ww-past-stands" style={{ marginTop: 8, paddingTop: 8 }}>
                {partnerships.slice(-4, -1).map((p) => (
                  <span key={p.standNumber} className="ww-past-chip mono">
                    Stand #{p.standNumber}: {p.runs} ({p.balls})
                  </span>
                ))}
              </div>
            )}

            {/* 3 Telemetry Mini-Cards (Run Rate, Boundary %, Strike Rate) */}
            <div className="ww-telemetry-trio">
              <div className="ww-telemetry-tile">
                <BarChart2 size={18} color="#F59E0B" />
                <div>
                  <div className="ww-tel-label">Run Rate</div>
                  <div className="ww-tel-val mono">{standRunRate}</div>
                </div>
              </div>
              <div className="ww-telemetry-tile">
                <Disc size={18} color="#F59E0B" />
                <div>
                  <div className="ww-tel-label">Boundary %</div>
                  <div className="ww-tel-val mono">{boundaryPct}%</div>
                </div>
              </div>
              <div className="ww-telemetry-tile">
                <Zap size={18} color="#FACC15" />
                <div>
                  <div className="ww-tel-label">Strike Rate</div>
                  <div className="ww-tel-val mono">{standStrikeRate}</div>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Bottom 5-Tile Outcome Matrix + Honest Tracking Note */}
        <div className="ww-bottom-bar">
          <div className="ww-stats-grid">
            <div className="ww-stat-tile" style={{ borderTopColor: '#818CF8' }}>
              <div className="ww-stat-label">Dots</div>
              <div className="ww-stat-val mono" style={{ color: '#A5B4FC' }}>{dotBalls}</div>
            </div>
            <div className="ww-stat-tile" style={{ borderTopColor: '#38BDF8' }}>
              <div className="ww-stat-label">1s &amp; 2s / 3s</div>
              <div className="ww-stat-val mono" style={{ color: '#38BDF8' }}>{ones + twos + threes}</div>
            </div>
            <div className="ww-stat-tile" style={{ borderTopColor: '#FB923C' }}>
              <div className="ww-stat-label">Fours</div>
              <div className="ww-stat-val mono" style={{ color: '#FB923C' }}>{fours}</div>
            </div>
            <div className="ww-stat-tile" style={{ borderTopColor: '#FACC15' }}>
              <div className="ww-stat-label">Sixes</div>
              <div className="ww-stat-val mono" style={{ color: '#FACC15' }}>{sixes}</div>
            </div>
            <div className="ww-stat-tile" style={{ borderTopColor: '#F43F5E' }}>
              <div className="ww-stat-label">Extras</div>
              <div className="ww-stat-val mono" style={{ color: '#FB7185' }}>{extrasCount}</div>
            </div>
          </div>

          <div className="ww-disclosure">
            <Info size={14} color="#F59E0B" style={{ flexShrink: 0 }} />
            <span>{trackingDisclosure}</span>
          </div>
        </div>
      </div>
    </section>
  );
}
