import { useState } from 'react';

export default function BroadcastImage({
  src,
  alt,
  className = '',
  style = {},
  eager = false,
}) {
  const [failed, setFailed] = useState(false);
  const [loaded, setLoaded] = useState(false);

  if (failed || !src) {
    return (
      <div
        className={className}
        style={{
          background:
            'linear-gradient(135deg, rgba(0, 168, 89, 0.2), rgba(249, 115, 22, 0.16))',
          ...style,
        }}
        role="img"
        aria-label={alt}
      />
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      loading={eager ? 'eager' : 'lazy'}
      onLoad={() => setLoaded(true)}
      onError={() => setFailed(true)}
      className={className}
      style={{
        opacity: loaded ? undefined : 0.3,
        transition: 'opacity 320ms ease',
        ...style,
      }}
    />
  );
}
