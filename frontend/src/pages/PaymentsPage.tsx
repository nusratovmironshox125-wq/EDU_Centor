import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, unwrap, type Billing } from '../api';
import { download } from '../api/http';
import { StudentSearch } from '../components/Pickers';
import { Card, Empty, ErrorBox, Loader, Table } from '../components/ui';
import { currentPeriod, dateTime, money } from '../lib/format';

type Payment = Billing['schemas']['PaymentResponse'];
type Method = NonNullable<Payment['method']>;

export const METHOD: Record<Method, string> = { CASH: 'Naqd', CARD: 'Karta', TRANSFER: "O'tkazma" };

export function PaymentsPage() {
  const [page, setPage] = useState(0);
  const [method, setMethod] = useState<'' | Method>('');
  const payments = useQuery({
    queryKey: ['payments', page, method],
    queryFn: () => unwrap(api.billing.GET('/api/v1/payments', {
      params: { query: { page, size: 20, sort: ['paidAt,desc'], method: method || undefined } },
    })),
  });
  const data = payments.data;
  return (
    <>
      <h1>To'lovlar</h1>
      <AddPayment />
      <Card
        title="To'lovlar tarixi"
        actions={
          <select value={method} onChange={(e) => setMethod(e.target.value as '' | Method)} aria-label="To'lov usuli">
            <option value="">Barcha usullar</option>
            {Object.entries(METHOD).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        }
      >
        <Loader loading={payments.isLoading} error={payments.error}>
          {data?.content?.length === 0 && <Empty>To'lovlar yo'q</Empty>}
          <PaymentsTable payments={data?.content ?? []} showStudent />
          {(data?.totalPages ?? 0) > 1 && (
            <div className="pager">
              <button disabled={data?.first} onClick={() => setPage((p) => p - 1)}>
                ←
              </button>
              <span>
                {(data?.page ?? 0) + 1} / {data?.totalPages}
              </span>
              <button disabled={data?.last} onClick={() => setPage((p) => p + 1)}>
                →
              </button>
            </div>
          )}
        </Loader>
      </Card>
      <BillingCycle />
    </>
  );
}

export function PaymentsTable({ payments, showStudent }: { payments: Payment[]; showStudent?: boolean }) {
  const [error, setError] = useState<unknown>(null);
  return (
    <>
      <ErrorBox error={error} />
      <Table>
        <thead>
          <tr>
            <th>Sana</th>
            {showStudent && <th>O'quvchi</th>}
            <th>Summa</th>
            <th>Usul</th>
            <th>Qaysi oylar uchun</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {payments.map((p) => (
            <tr key={p.id}>
              <td>{dateTime(p.paidAt)}</td>
              {showStudent && <td>{p.studentName}</td>}
              <td>{money(p.amount)}</td>
              <td>{METHOD[p.method as Method] ?? p.method}</td>
              <td>
                {p.allocations?.map((a) => `${a.period}: ${money(a.amount)}`).join(', ') || '—'}
                {(p.unallocated ?? 0) > 0 && <div className="muted">Avans: {money(p.unallocated)}</div>}
              </td>
              <td>
                <button
                  className="link"
                  onClick={() => download(`/api/v1/payments/${p.id}/receipt`, `kvitansiya-${p.id}.pdf`).catch(setError)}
                >
                  Kvitansiya (PDF)
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </Table>
    </>
  );
}

/** A new Idempotency-Key per filled form: a double click or a retry never records the payment twice (BR-06). */
function AddPayment() {
  const queryClient = useQueryClient();
  const [student, setStudent] = useState<{ id: string; fullName: string } | null>(null);
  const [amount, setAmount] = useState('');
  const [method, setMethod] = useState<Method>('CASH');
  const [note, setNote] = useState('');
  const [key, setKey] = useState(() => crypto.randomUUID());
  const [saved, setSaved] = useState<Payment | null>(null);
  const add = useMutation({
    mutationFn: () => unwrap(api.billing.POST('/api/v1/payments', {
      params: { header: { 'Idempotency-Key': key } },
      body: { studentId: student!.id, amount: Number(amount), method, note: note || undefined },
    })),
    onSuccess: (payment) => {
      setSaved(payment);
      setStudent(null);
      setAmount('');
      setNote('');
      setKey(crypto.randomUUID());
      queryClient.invalidateQueries({ queryKey: ['payments'] });
      queryClient.invalidateQueries({ queryKey: ['debtors'] });
    },
  });
  function submit(event: FormEvent) {
    event.preventDefault();
    if (student) add.mutate();
  }
  return (
    <Card title="To'lov qabul qilish">
      <form className="form" onSubmit={submit}>
        <label>
          O'quvchi
          <StudentSearch value={student} onChange={setStudent} />
        </label>
        <div className="row">
          <label>
            Summa (so'm)
            <input type="number" min="1000" step="1000" value={amount} onChange={(e) => setAmount(e.target.value)} required />
          </label>
          <label>
            Usul
            <select value={method} onChange={(e) => setMethod(e.target.value as Method)}>
              {Object.entries(METHOD).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          <label>
            Izoh
            <input value={note} onChange={(e) => setNote(e.target.value)} />
          </label>
        </div>
        <ErrorBox error={add.error} />
        <button className="primary" disabled={add.isPending || !student}>
          Qabul qilish
        </button>
        {saved && (
          <p className="ok">
            {saved.studentName}: {money(saved.amount)} qabul qilindi.{' '}
            <button
              type="button"
              className="link"
              onClick={() => void download(`/api/v1/payments/${saved.id}/receipt`, `kvitansiya-${saved.id}.pdf`)}
            >
              Kvitansiyani yuklab olish
            </button>
          </p>
        )}
      </form>
    </Card>
  );
}

/** Monthly charges and statuses run on a schedule; the admin can also run them by hand. */
function BillingCycle() {
  const queryClient = useQueryClient();
  const [period, setPeriod] = useState(currentPeriod());
  const charges = useMutation({
    mutationFn: () => unwrap(api.billing.POST('/api/v1/billing/charges', { params: { query: { period } } })),
    onSuccess: () => queryClient.invalidateQueries(),
  });
  const statuses = useMutation({
    mutationFn: () => unwrap(api.billing.POST('/api/v1/billing/statuses/recalculate')),
    onSuccess: () => queryClient.invalidateQueries(),
  });
  return (
    <Card title="Oylik hisob-kitob">
      <div className="row">
        <label>
          Oy
          <input type="month" value={period} onChange={(e) => setPeriod(e.target.value)} />
        </label>
        <button onClick={() => charges.mutate()} disabled={charges.isPending}>
          Oylik to'lovlarni yaratish
        </button>
        <button onClick={() => statuses.mutate()} disabled={statuses.isPending}>
          Statuslarni qayta hisoblash
        </button>
      </div>
      {charges.data && <p className="ok">{charges.data.created ?? 0} ta yangi oylik to'lov yaratildi.</p>}
      {statuses.data && <p className="ok">{statuses.data.changed ?? 0} ta status o'zgardi.</p>}
      <ErrorBox error={charges.error ?? statuses.error} />
    </Card>
  );
}
