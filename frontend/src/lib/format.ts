const TASHKENT = 'Asia/Tashkent';

/** 1250000 → "1 250 000 so'm". */
export function money(value: number | undefined | null): string {
  if (value === undefined || value === null) return '—';
  const text = Math.round(value).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  return `${text} so'm`;
}

export function percent(value: number | undefined | null, digits = 1): string {
  if (value === undefined || value === null) return '—';
  return `${Number(value.toFixed(digits))}%`;
}

/** "2026-12-09" or an ISO instant → "09.12.2026". */
export function date(value: string | undefined | null): string {
  if (!value) return '—';
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-');
    return `${d}.${m}.${y}`;
  }
  return new Intl.DateTimeFormat('ru-RU', { timeZone: TASHKENT, day: '2-digit', month: '2-digit', year: 'numeric' })
    .format(new Date(value));
}

export function dateTime(value: string | undefined | null): string {
  if (!value) return '—';
  return new Intl.DateTimeFormat('ru-RU', {
    timeZone: TASHKENT, day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  }).format(new Date(value));
}

/** 754 → "12:34". */
export function clock(seconds: number): string {
  const s = Math.max(0, Math.floor(seconds));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}

/** Today in Tashkent as YYYY-MM-DD. */
export function today(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: TASHKENT }).format(new Date());
}

export function currentPeriod(): string {
  return today().slice(0, 7);
}

export const PAYMENT_STATUS: Record<string, string> = {
  PAID: "To'langan",
  PARTIAL: "Qisman",
  PENDING: 'Kutilmoqda',
  OVERDUE: "Muddati o'tgan",
  FROZEN: 'Muzlatilgan',
};

export const ATTENDANCE: Record<string, string> = { PRESENT: 'Keldi', LATE: 'Kechikdi', ABSENT: 'Kelmadi' };

export const RISK_REASON: Record<string, string> = {
  CONSECUTIVE_ABSENCES: 'Ketma-ket darsga kelmagan',
  LOW_ATTENDANCE: 'Davomat past',
  FALLING_GRADES: 'Baholar pasaygan',
  OVERDUE_DEBT: "To'lov kechikkan",
  NO_VIDEO_ACTIVITY: "Video darslarni ko'rmagan",
  MISSED_ASSIGNMENTS: 'Vazifalar topshirilmagan',
};

export const ROLE: Record<string, string> = { ADMIN: 'Admin', TEACHER: 'Ustoz', STUDENT: "O'quvchi", PARENT: 'Ota-ona' };
