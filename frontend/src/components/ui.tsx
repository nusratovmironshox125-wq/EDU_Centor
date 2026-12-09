import type { ReactNode } from 'react';
import { ApiError } from '../api';
import { PAYMENT_STATUS } from '../lib/format';

export function Card({ title, actions, children }: { title?: ReactNode; actions?: ReactNode; children: ReactNode }) {
  return (
    <section className="card">
      {(title || actions) && (
        <header className="card-header">
          {title && <h2>{title}</h2>}
          {actions && <div className="card-actions">{actions}</div>}
        </header>
      )}
      {children}
    </section>
  );
}

export function Stat({ label, value, tone }: { label: string; value: ReactNode; tone?: 'good' | 'warn' | 'bad' }) {
  return (
    <div className={`stat ${tone ?? ''}`}>
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  );
}

export function Spinner() {
  return <div className="spinner" role="status" aria-label="Yuklanmoqda" />;
}

export function ErrorBox({ error }: { error: unknown }) {
  if (!error) return null;
  const message = error instanceof ApiError ? error.message : 'Kutilmagan xatolik yuz berdi';
  const fields = error instanceof ApiError ? error.fieldErrors : [];
  return (
    <div className="error" role="alert">
      {message}
      {fields.length > 0 && (
        <ul>
          {fields.map((f) => (
            <li key={`${f.field}-${f.message}`}>
              {f.field}: {f.message}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function Empty({ children }: { children: ReactNode }) {
  return <p className="empty">{children}</p>;
}

/** Spinner while loading, the error if any, otherwise the content. */
export function Loader({ loading, error, children }: { loading: boolean; error: unknown; children: ReactNode }) {
  if (loading) return <Spinner />;
  if (error) return <ErrorBox error={error} />;
  return <>{children}</>;
}

const PAYMENT_TONE: Record<string, string> = {
  PAID: 'green',
  PENDING: 'grey',
  PARTIAL: 'yellow',
  OVERDUE: 'red',
  FROZEN: 'blue',
};

/** Colored payment mark; teachers see only this, never the amounts (BR-15). */
export function PaymentBadge({ status }: { status?: string | null }) {
  if (!status) return <span className="badge grey">—</span>;
  return <span className={`badge ${PAYMENT_TONE[status] ?? 'grey'}`}>{PAYMENT_STATUS[status] ?? status}</span>;
}

const RISK_TEXT: Record<string, string> = { GREEN: 'Yashil', YELLOW: 'Sariq', RED: 'Qizil' };

export function RiskBadge({ level, score }: { level?: string | null; score?: number | null }) {
  if (!level) return <span className="badge grey">—</span>;
  return (
    <span className={`badge ${level.toLowerCase()}`}>
      {RISK_TEXT[level] ?? level}
      {score !== undefined && score !== null && ` · ${score}`}
    </span>
  );
}

export function Tabs<T extends string>({ tabs, value, onChange }: {
  tabs: { id: T; label: string }[];
  value: T;
  onChange: (id: T) => void;
}) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((tab) => (
        <button
          key={tab.id}
          role="tab"
          aria-selected={tab.id === value}
          className={tab.id === value ? 'active' : ''}
          onClick={() => onChange(tab.id)}
        >
          {tab.label}
        </button>
      ))}
    </div>
  );
}

/** Horizontally scrollable table on phones. */
export function Table({ children }: { children: ReactNode }) {
  return (
    <div className="table-wrap">
      <table>{children}</table>
    </div>
  );
}
