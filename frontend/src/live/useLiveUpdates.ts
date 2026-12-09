import { useEffect, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { useQueryClient } from '@tanstack/react-query';
import { tokens } from '../api/tokens';

export interface LiveUpdate {
  kind?: string;
  studentId?: string;
  groupId?: string;
  at?: string;
}

/**
 * STOMP over WebSocket (insight-service, through the gateway at /ws). The token goes in the CONNECT frame; on
 * every update the cached data is refetched, so dashboards and payment badges change without a reload.
 */
export function useLiveUpdates(enabled: boolean): { connected: boolean; last: LiveUpdate | null } {
  const queryClient = useQueryClient();
  const [connected, setConnected] = useState(false);
  const [last, setLast] = useState<LiveUpdate | null>(null);

  useEffect(() => {
    if (!enabled) return;
    const scheme = window.location.protocol === 'https:' ? 'wss' : 'ws';
    const client = new Client({
      brokerURL: `${scheme}://${window.location.host}/ws`,
      reconnectDelay: 5000,
      // Read the token on every (re)connect: it is refreshed every 15 minutes.
      beforeConnect: (c) => {
        c.connectHeaders = { Authorization: `Bearer ${tokens.access() ?? ''}` };
      },
      onConnect: () => {
        setConnected(true);
        client.subscribe('/user/queue/updates', (message) => {
          try {
            setLast(JSON.parse(message.body) as LiveUpdate);
          } catch {
            setLast({});
          }
          queryClient.invalidateQueries();
        });
      },
      onWebSocketClose: () => setConnected(false),
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [enabled, queryClient]);

  return { connected, last };
}
