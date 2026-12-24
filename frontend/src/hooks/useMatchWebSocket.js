import { useEffect, useRef, useState } from 'react';
import { MatchWebSocketClient } from '../services/wsClient';

export function useMatchWebSocket({ matchId, initialSeq = 0, enabled = true, onBall, onEvent }) {
  const [status, setStatus] = useState('connecting');
  const [lastSeq, setLastSeq] = useState(initialSeq);

  const onBallRef = useRef(onBall);
  const onEventRef = useRef(onEvent);
  const clientRef = useRef(null);

  useEffect(() => {
    onBallRef.current = onBall;
  }, [onBall]);

  useEffect(() => {
    onEventRef.current = onEvent;
  }, [onEvent]);

  useEffect(() => {
    if (initialSeq > lastSeq) {
      setLastSeq(initialSeq);
      clientRef.current?.setLastSeq(initialSeq);
    }
  }, [initialSeq, lastSeq]);

  useEffect(() => {
    if (!enabled || !matchId) return undefined;

    const client = new MatchWebSocketClient({
      matchId,
      initialSeq,
      onBall: (ball) => {
        setLastSeq((prev) => Math.max(prev, ball.seq));
        onBallRef.current?.(ball);
      },
      onEvent: (evt) => {
        onEventRef.current?.(evt);
      },
      onStatusChange: (nextStatus) => {
        setStatus(nextStatus);
      },
    });

    clientRef.current = client;
    client.connect();

    return () => {
      client.disconnect();
      clientRef.current = null;
    };
    // Intentionally reconnect only when matchId or enabled changes
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [matchId, enabled]);

  return { status, lastSeq };
}
