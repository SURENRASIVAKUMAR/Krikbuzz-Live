export default function Skeleton({ height = 20, width = '100%', style = {} }) {
  return (
    <div
      className="skeleton"
      style={{ height, width, ...style }}
      aria-hidden="true"
    />
  );
}

export function ArenaLoader({ label = 'Syncing live cricket telemetry...' }) {
  return (
    <div className="arena-loader-box" role="status" aria-live="polite">
      <div className="arena-radar" aria-hidden="true">
        <span className="arena-radar-ring" />
        <span className="arena-radar-core" />
      </div>
      <div className="arena-loader-text">{label}</div>
    </div>
  );
}
