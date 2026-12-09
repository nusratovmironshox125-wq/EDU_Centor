import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { download } from '../api/http';
import { GroupSelect } from '../components/Pickers';
import { Card, Empty, ErrorBox, Loader, Stat, Table } from '../components/ui';
import { date, money } from '../lib/format';

export function DebtorsPage() {
  const [groupId, setGroupId] = useState('');
  const [period, setPeriod] = useState('');
  const [minDays, setMinDays] = useState('');
  const [page, setPage] = useState(0);
  const [exportError, setExportError] = useState<unknown>(null);
  const filters = {
    groupId: groupId || undefined,
    period: period || undefined,
    minDays: minDays ? Number(minDays) : undefined,
  };
  const debtors = useQuery({
    queryKey: ['debtors', filters, page],
    queryFn: () => unwrap(api.billing.GET('/api/v1/payments/debtors', {
      params: { query: { ...filters, page, size: 50, sort: ['dueDate,asc'] } },
    })),
  });
  const rows = debtors.data?.content ?? [];
  const total = rows.reduce((sum, r) => sum + (r.debt ?? 0), 0);

  function exportExcel() {
    const params = new URLSearchParams();
    Object.entries(filters).forEach(([k, v]) => v !== undefined && params.set(k, String(v)));
    download(`/api/v1/payments/debtors/export?${params}`, 'qarzdorlar.xlsx').catch(setExportError);
  }

  return (
    <>
      <h1>Qarzdorlar</h1>
      <Card>
        <div className="row filters">
          <GroupSelect value={groupId} onChange={(v) => { setGroupId(v); setPage(0); }} />
          <label>
            Oy
            <input type="month" value={period} onChange={(e) => { setPeriod(e.target.value); setPage(0); }} />
          </label>
          <label>
            Kamida kun kechikkan
            <input type="number" min="0" value={minDays} onChange={(e) => { setMinDays(e.target.value); setPage(0); }} />
          </label>
          <button onClick={exportExcel}>Excel'ga yuklab olish</button>
        </div>
        <ErrorBox error={exportError} />
      </Card>
      <Loader loading={debtors.isLoading} error={debtors.error}>
        <div className="stats">
          <Stat label="Qatorlar" value={debtors.data?.totalElements ?? 0} />
          <Stat label="Sahifadagi qarz" value={money(total)} tone={total > 0 ? 'bad' : 'good'} />
        </div>
        <Card>
          {rows.length === 0 && <Empty>Qarzdorlar yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>O'quvchi</th>
                <th>Guruh</th>
                <th>Oy</th>
                <th>Hisoblangan</th>
                <th>To'langan</th>
                <th>Qarz</th>
                <th>Muddat</th>
                <th>Kechikish</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={`${r.studentId}-${r.groupId}-${r.period}`}>
                  <td>{r.fullName}</td>
                  <td>{r.groupName}</td>
                  <td>{r.period}</td>
                  <td>{money(r.amount)}</td>
                  <td>{money(r.paid)}</td>
                  <td className="bad">{money(r.debt)}</td>
                  <td>{date(r.dueDate)}</td>
                  <td>{(r.overdueDays ?? 0) > 0 ? `${r.overdueDays} kun` : '—'}</td>
                </tr>
              ))}
            </tbody>
          </Table>
          {(debtors.data?.totalPages ?? 0) > 1 && (
            <div className="pager">
              <button disabled={debtors.data?.first} onClick={() => setPage((p) => p - 1)}>←</button>
              <span>{page + 1} / {debtors.data?.totalPages}</span>
              <button disabled={debtors.data?.last} onClick={() => setPage((p) => p + 1)}>→</button>
            </div>
          )}
        </Card>
      </Loader>
    </>
  );
}
