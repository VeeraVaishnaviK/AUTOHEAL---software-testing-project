import { useEffect, useRef, useState } from 'react';
import { api } from '../services/api';

const EVENT_TYPES = [
  'CONNECTED',
  'RUN_STARTED',
  'TEST_STARTED',
  'STEP_FAILED',
  'HEALING_TRIGGERED',
  'CANDIDATE_SCORED',
  'HEALING_DECISION',
  'RETRY_RESULT',
  'TEST_FINISHED',
  'RUN_FINISHED',
  'STOP_REQUESTED',
  'RUN_ERROR',
];

export function useEventSource() {
  const [events, setEvents] = useState([]);
  const [connected, setConnected] = useState(false);
  const reconnectTimer = useRef(null);

  useEffect(() => {
    let closed = false;
    let source = null;

    api.getRecentEvents()
      .then((recent) => {
        if (!closed && Array.isArray(recent)) {
          setEvents(recent);
        }
      })
      .catch(() => {});

    function connect() {
      if (closed) return;
      source = new EventSource(api.sseUrl());

      source.onopen = () => {
        if (!closed) setConnected(true);
      };

      const handler = (e) => {
        try {
          const parsed = JSON.parse(e.data);
          setEvents((prev) => [...prev.slice(-299), parsed]);
        } catch {
          // ignore malformed event
        }
      };

      EVENT_TYPES.forEach((t) => source.addEventListener(t, handler));
      source.onmessage = handler;

      source.onerror = () => {
        setConnected(false);
        source.close();
        if (!closed) {
          reconnectTimer.current = setTimeout(connect, 2500);
        }
      };
    }

    connect();

    return () => {
      closed = true;
      if (reconnectTimer.current) clearTimeout(reconnectTimer.current);
      if (source) source.close();
    };
  }, []);

  const clearEvents = () => setEvents([]);

  return { events, connected, clearEvents };
}
