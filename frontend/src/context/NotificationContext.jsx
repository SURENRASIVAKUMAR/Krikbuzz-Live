import { createContext, useCallback, useContext, useState } from 'react';

const NotificationContext = createContext(null);

export function NotificationProvider({ children }) {
  const [toasts, setToasts] = useState([]);

  const pushToast = useCallback((title, message, variant = 'info') => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
    setToasts((prev) => [{ id, title, message, variant }, ...prev].slice(0, 4));
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4500);
  }, []);

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  return (
    <NotificationContext.Provider value={{ toasts, pushToast, dismissToast }}>
      {children}
      {toasts.length > 0 && (
        <div
          style={{
            position: 'fixed',
            bottom: 20,
            right: 20,
            zIndex: 60,
            display: 'flex',
            flexDirection: 'column',
            gap: 10,
            maxWidth: 360,
            width: 'calc(100vw - 32px)',
          }}
        >
          {toasts.map((t) => (
            <div
              key={t.id}
              className="card"
              style={{
                padding: '12px 14px',
                borderLeft: `4px solid ${
                  t.variant === 'wicket'
                    ? 'var(--accent-red)'
                    : t.variant === 'success'
                    ? 'var(--accent-emerald)'
                    : 'var(--accent-orange)'
                }`,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <strong style={{ fontSize: '0.88rem' }}>{t.title}</strong>
                <button
                  type="button"
                  className="btn-ghost"
                  style={{ border: 'none', cursor: 'pointer', fontSize: '0.85rem' }}
                  onClick={() => dismissToast(t.id)}
                >
                  ×
                </button>
              </div>
              {t.message && (
                <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginTop: 3 }}>
                  {t.message}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  return useContext(NotificationContext);
}
