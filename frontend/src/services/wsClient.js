function resolveWsBase() {
  const configured = import.meta.env.VITE_WS_BASE_URL;
  if (configured) return configured.replace(/\/$/, '');
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${protocol}//${window.location.host}`;
}

export class MatchWebSocketClient {
  constructor({ matchId, initialSeq = 0, onBall, onEvent, onStatusChange }) {
    this.matchId = matchId;
    this.lastSeq = initialSeq;
    this.onBall = onBall;
    this.onEvent = onEvent;
    this.onStatusChange = onStatusChange;
    this.ws = null;
    this.closedByUser = false;
    this.reconnectAttempts = 0;
    this.reconnectTimer = null;
  }

  setLastSeq(seq) {
    if (typeof seq === 'number' && seq > this.lastSeq) {
      this.lastSeq = seq;
    }
  }

  connect() {
    this.closedByUser = false;
    this.clearTimer();
    const base = resolveWsBase();
    const url = `${base}/ws?matchId=${encodeURIComponent(this.matchId)}&since=${this.lastSeq}`;
    this.onStatusChange?.(this.reconnectAttempts > 0 ? 'reconnecting' : 'connecting');

    try {
      this.ws = new WebSocket(url);
    } catch {
      this.scheduleReconnect();
      return;
    }

    this.ws.onopen = () => {
      this.reconnectAttempts = 0;
      this.onStatusChange?.('live');
    };

    this.ws.onmessage = (event) => {
      try {
        const msg = JSON.parse(event.data);
        if (msg.type === 'ball' && typeof msg.seq === 'number') {
          if (msg.seq <= this.lastSeq) {
            return; // Deduplicate already-processed sequence numbers
          }
          this.lastSeq = msg.seq;
          this.onBall?.(msg);
        } else {
          this.onEvent?.(msg);
        }
      } catch {
        // Ignore malformed non-JSON frames
      }
    };

    this.ws.onerror = () => {
      // onclose handles reconnection
    };

    this.ws.onclose = () => {
      if (!this.closedByUser) {
        this.onStatusChange?.('reconnecting');
        this.scheduleReconnect();
      } else {
        this.onStatusChange?.('offline');
      }
    };
  }

  scheduleReconnect() {
    this.clearTimer();
    const delay = Math.min(1000 * Math.pow(2, this.reconnectAttempts), 10000);
    this.reconnectAttempts += 1;
    this.reconnectTimer = setTimeout(() => {
      if (!this.closedByUser) {
        this.connect();
      }
    }, delay);
  }

  clearTimer() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }

  disconnect() {
    this.closedByUser = true;
    this.clearTimer();
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
  }
}
