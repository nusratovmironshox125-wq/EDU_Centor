import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { Card, Empty, Loader } from '../components/ui';
import { dateTime } from '../lib/format';

const ICON: Record<string, string> = {
  NEW_ASSIGNMENT: '📝',
  ABSENCE: '🚫',
  DEBT_REMINDER: '💳',
  PAYMENT_CONFIRMED: '✅',
  RISK_RED: '⚠️',
  WEEKLY_SUMMARY: '📊',
};

export function NotificationsPage() {
  const queryClient = useQueryClient();
  const [unread, setUnread] = useState(false);
  const [page, setPage] = useState(0);
  const list = useQuery({
    queryKey: ['notifications', 'list', unread, page],
    queryFn: () => unwrap(api.notification.GET('/api/v1/notifications', {
      params: { query: { unread: unread || undefined, page, size: 20 } },
    })),
  });
  const markRead = useMutation({
    mutationFn: (id: string) => unwrap(api.notification.PATCH('/api/v1/notifications/{id}/read', {
      params: { path: { id } },
    })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });
  const data = list.data;
  return (
    <>
      <h1>Xabarlar</h1>
      <Card
        actions={
          <label className="inline">
            <input type="checkbox" checked={unread} onChange={(e) => { setUnread(e.target.checked); setPage(0); }} /> Faqat
            o'qilmaganlar
          </label>
        }
      >
        <Loader loading={list.isLoading} error={list.error}>
          {data?.content?.length === 0 && <Empty>Xabarlar yo'q</Empty>}
          <ul className="list notifications">
            {data?.content?.map((n) => (
              <li key={n.id} className={n.readAt ? 'read' : 'unread'}>
                <span className="icon" aria-hidden>
                  {ICON[n.type ?? ''] ?? '🔔'}
                </span>
                <div>
                  <strong>{n.title}</strong>
                  <p className="pre">{n.body}</p>
                  <small className="muted">{dateTime(n.createdAt)}</small>
                </div>
                {!n.readAt && (
                  <button className="link" onClick={() => markRead.mutate(n.id!)} disabled={markRead.isPending}>
                    O'qildi
                  </button>
                )}
              </li>
            ))}
          </ul>
          {(data?.totalPages ?? 0) > 1 && (
            <div className="pager">
              <button disabled={data?.first} onClick={() => setPage((p) => p - 1)}>←</button>
              <span>{page + 1} / {data?.totalPages}</span>
              <button disabled={data?.last} onClick={() => setPage((p) => p + 1)}>→</button>
            </div>
          )}
        </Loader>
      </Card>
    </>
  );
}
