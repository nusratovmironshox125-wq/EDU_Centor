import { useQuery } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { useStudentPicker } from '../components/Pickers';
import { Card, Empty, Loader, PaymentBadge, Stat, Table } from '../components/ui';
import { date, money } from '../lib/format';
import { PaymentsTable } from './PaymentsPage';

/** Student or parent: debt, the month-by-month calendar, and payments with receipts. */
export function MyPaymentsPage() {
  const { studentId, picker } = useStudentPicker();
  const path = { params: { path: { studentId: studentId! } } };
  const debt = useQuery({
    queryKey: ['my-payments', studentId, 'debt'],
    enabled: !!studentId,
    queryFn: () => unwrap(api.billing.GET('/api/v1/students/{studentId}/debt', path)),
  });
  const calendar = useQuery({
    queryKey: ['my-payments', studentId, 'calendar'],
    enabled: !!studentId,
    queryFn: () => unwrap(api.billing.GET('/api/v1/students/{studentId}/payment-calendar', path)),
  });
  const payments = useQuery({
    queryKey: ['my-payments', studentId, 'payments'],
    enabled: !!studentId,
    queryFn: () => unwrap(api.billing.GET('/api/v1/students/{studentId}/payments', path)),
  });
  const d = debt.data;
  return (
    <>
      <h1>To'lovlar</h1>
      {picker}
      <Loader loading={debt.isLoading && !!studentId} error={debt.error}>
        {d && (
          <div className="stats">
            <Stat label="Qarz" value={money(d.totalDebt)} tone={(d.totalDebt ?? 0) > 0 ? 'bad' : 'good'} />
            {(d.credit ?? 0) > 0 && <Stat label="Avans" value={money(d.credit)} tone="good" />}
            {(d.maxOverdueDays ?? 0) > 0 && <Stat label="Eng ko'p kechikish" value={`${d.maxOverdueDays} kun`} tone="bad" />}
          </div>
        )}
      </Loader>
      <Card title="To'lov kalendari">
        <Loader loading={calendar.isLoading && !!studentId} error={calendar.error}>
          {calendar.data?.length === 0 && <Empty>Hali hisob yo'q</Empty>}
          <Table>
            <thead>
              <tr>
                <th>Oy</th>
                <th>Summa</th>
                <th>Chegirma</th>
                <th>To'langan</th>
                <th>Qarz</th>
                <th>Muddat</th>
                <th>Holat</th>
              </tr>
            </thead>
            <tbody>
              {calendar.data?.map((c) => (
                <tr key={c.id}>
                  <td>{c.period}</td>
                  <td>{money(c.amount)}</td>
                  <td>{(c.discountAmount ?? 0) > 0 ? money(c.discountAmount) : '—'}</td>
                  <td>{money(c.paidAmount)}</td>
                  <td className={(c.debt ?? 0) > 0 ? 'bad' : ''}>{money(c.debt)}</td>
                  <td>{date(c.dueDate)}</td>
                  <td>
                    <PaymentBadge status={c.status} />
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Loader>
      </Card>
      <Card title="To'lovlar va kvitansiyalar">
        <Loader loading={payments.isLoading && !!studentId} error={payments.error}>
          {payments.data?.length === 0 && <Empty>Hali to'lov yo'q</Empty>}
          <PaymentsTable payments={payments.data ?? []} />
        </Loader>
      </Card>
    </>
  );
}
