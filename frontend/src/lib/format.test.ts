import { describe, expect, it } from 'vitest';
import { clock, date, money, percent } from './format';

describe('format', () => {
  it('money groups thousands with spaces', () => {
    expect(money(1250000)).toBe("1 250 000 so'm");
    expect(money(0)).toBe("0 so'm");
    expect(money(undefined)).toBe('—');
  });

  it('percent drops trailing zeros', () => {
    expect(percent(85)).toBe('85%');
    expect(percent(66.666)).toBe('66.7%');
    expect(percent(null)).toBe('—');
  });

  it('date turns a local date into dd.mm.yyyy', () => {
    expect(date('2026-12-09')).toBe('09.12.2026');
    expect(date(null)).toBe('—');
  });

  it('date shows an instant in Tashkent time', () => {
    // 20:30 UTC is already the next day in Tashkent (UTC+5)
    expect(date('2026-12-09T20:30:00Z')).toBe('10.12.2026');
  });

  it('clock shows minutes and seconds', () => {
    expect(clock(754)).toBe('12:34');
    expect(clock(5)).toBe('0:05');
    expect(clock(-3)).toBe('0:00');
  });
});
