export default function ScorecardTable({ innings }) {
  if (!innings) return null;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">
            {innings.battingTeam?.flagEmoji} {innings.battingTeam?.name} Batting
          </h3>
          <span className="badge badge-emerald mono">
            {innings.totalRuns}/{innings.wickets} ({innings.oversDisplay} ov)
          </span>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Batter</th>
                <th>Status</th>
                <th>R</th>
                <th>B</th>
                <th>4s</th>
                <th>6s</th>
                <th>SR</th>
              </tr>
            </thead>
            <tbody>
              {(innings.battingCard || []).map((b) => (
                <tr key={b.playerId}>
                  <td style={{ fontWeight: 700, color: 'var(--text-primary)' }}>
                    {b.name} {b.onStrike ? <span style={{ color: 'var(--accent-emerald)' }}>*</span> : ''}
                  </td>
                  <td style={{ fontSize: '0.8rem', color: b.out ? 'var(--accent-red)' : 'var(--accent-emerald)' }}>
                    {b.dismissalText || (b.out ? 'Out' : 'Not out')}
                  </td>
                  <td className="mono" style={{ fontWeight: 800, color: 'var(--text-primary)' }}>
                    {b.runs}
                  </td>
                  <td className="mono">{b.balls}</td>
                  <td className="mono">{b.fours}</td>
                  <td className="mono">{b.sixes}</td>
                  <td className="mono">{b.strikeRate}</td>
                </tr>
              ))}
              {(!innings.battingCard || innings.battingCard.length === 0) && (
                <tr>
                  <td colSpan={7} style={{ color: 'var(--text-muted)', textAlign: 'center', padding: 18 }}>
                    No batters have faced a ball yet in this innings.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <div
          style={{
            marginTop: 12,
            paddingTop: 10,
            borderTop: '1px solid var(--border-subtle)',
            display: 'flex',
            flexWrap: 'wrap',
            justifyContent: 'space-between',
            gap: 10,
            fontSize: '0.83rem',
            color: 'var(--text-muted)',
          }}
        >
          <span>
            Extras: <strong className="mono" style={{ color: 'var(--text-primary)' }}>{innings.extras}</strong> (wd {innings.wides}, nb{' '}
            {innings.noBalls}, b {innings.byes}, lb {innings.legByes})
          </span>
          <span>
            Run Rate: <strong className="mono" style={{ color: 'var(--accent-emerald)' }}>{innings.runRate}</strong>
          </span>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title">
            {innings.bowlingTeam?.flagEmoji} {innings.bowlingTeam?.name} Bowling
          </h3>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Bowler</th>
                <th>O</th>
                <th>R</th>
                <th>W</th>
                <th>WD</th>
                <th>NB</th>
                <th>ECO</th>
              </tr>
            </thead>
            <tbody>
              {(innings.bowlingCard || []).map((bw) => (
                <tr key={bw.playerId}>
                  <td style={{ fontWeight: 700, color: 'var(--text-primary)' }}>{bw.name}</td>
                  <td className="mono">{bw.overs}</td>
                  <td className="mono">{bw.runsConceded}</td>
                  <td className="mono" style={{ fontWeight: 800, color: 'var(--accent-orange)' }}>
                    {bw.wickets}
                  </td>
                  <td className="mono">{bw.wides}</td>
                  <td className="mono">{bw.noBalls}</td>
                  <td className="mono">{bw.economy}</td>
                </tr>
              ))}
              {(!innings.bowlingCard || innings.bowlingCard.length === 0) && (
                <tr>
                  <td colSpan={7} style={{ color: 'var(--text-muted)', textAlign: 'center', padding: 18 }}>
                    No overs bowled yet.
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
