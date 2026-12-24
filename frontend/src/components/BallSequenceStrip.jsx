export function classifyBallChip(ball) {
  if (ball.wicket) return 'wicket';
  if (ball.extraType && ball.extraType !== 'NONE') return 'extra';
  if (ball.runsOffBat === 6) return 'six';
  if (ball.runsOffBat === 4) return 'four';
  return '';
}

export default function BallSequenceStrip({ balls = [], maxItems = 12 }) {
  const recent = balls.slice(-maxItems);

  if (recent.length === 0) {
    return (
      <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
        Waiting for first delivery...
      </div>
    );
  }

  return (
    <div className="ball-strip" aria-label="Recent deliveries">
      {recent.map((ball) => (
        <span
          key={ball.seq}
          className={`ball-chip ${classifyBallChip(ball)}`}
          title={`Seq #${ball.seq} • Over ${ball.overNumber}.${ball.ballInOver}: ${ball.shortLabel}`}
        >
          {ball.shortLabel}
        </span>
      ))}
    </div>
  );
}
