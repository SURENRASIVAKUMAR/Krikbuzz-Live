const TEAM_COLORS = {
  IND: '#1E40AF',
  AUS: '#0D7A5F',
  ENG: '#B91C1C',
  SA: '#166534',
};

export default function TeamBadge({ team, size = 38 }) {
  const code = team?.shortName || team?.code || 'KB';
  const bg = TEAM_COLORS[code.toUpperCase()] || '#0D7A5F';

  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: 10,
        background: bg,
        color: '#FFFFFF',
        display: 'grid',
        placeItems: 'center',
        fontFamily: 'var(--font-display)',
        fontWeight: 700,
        fontSize: Math.max(10, Math.round(size * 0.3)),
        letterSpacing: '0.04em',
        border: '1px solid rgba(255, 255, 255, 0.16)',
        boxShadow: '0 4px 10px -4px rgba(17, 19, 23, 0.32)',
        flexShrink: 0,
      }}
      title={team?.name || code}
    >
      {code}
    </div>
  );
}
