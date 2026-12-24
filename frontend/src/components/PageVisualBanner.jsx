import BroadcastImage from './BroadcastImage';

export default function PageVisualBanner({
  image,
  alt = 'Cricket stadium panorama',
  eyebrow,
  title,
  subtitle,
  badges = [],
  actions = null,
  accent = 'emerald',
  objectPosition = 'center center',
}) {
  return (
    <section className={`page-visual-banner page-banner-${accent}`}>
      <BroadcastImage
        src={image}
        alt={alt}
        className="page-banner-bg"
        style={{ objectPosition }}
        eager
      />
      <div className="page-banner-scrim" aria-hidden="true" />

      <div className="page-banner-inner">
        <div style={{ maxWidth: 680 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
            {eyebrow && <span className="page-banner-eyebrow">{eyebrow}</span>}
            {badges.map((b, i) => (
              <span key={i} className={`badge ${b.className || 'badge-muted'}`} style={b.style}>
                {b.content}
              </span>
            ))}
          </div>

          <h1 className="page-banner-title">{title}</h1>
          {subtitle && <p className="page-banner-subtitle">{subtitle}</p>}
        </div>

        {actions && <div className="page-banner-actions">{actions}</div>}
      </div>
    </section>
  );
}
