import { describe, expect, it } from 'vitest';
import { addDays, clinicDate, dayLabel, doctorsBookedOn, minutesWaiting, weekStart } from './appointments';

describe('clinic dates', () => {
  it('uses the clinic time zone for "today"', () => {
    // 20:00 UTC is already 01:30 the next day in Kolkata.
    expect(clinicDate(0, new Date('2026-09-27T20:00:00Z'))).toBe('2026-09-28');
    expect(clinicDate(1, new Date('2026-09-27T10:00:00Z'))).toBe('2026-09-28');
  });

  it('adds days across month ends', () => {
    expect(addDays('2026-09-30', 1)).toBe('2026-10-01');
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28');
  });

  it('finds the Monday of a week', () => {
    expect(weekStart('2026-09-27')).toBe('2026-09-21'); // Sunday
    expect(weekStart('2026-09-28')).toBe('2026-09-28'); // Monday
    expect(weekStart('2026-10-01')).toBe('2026-09-28'); // Thursday
  });

  it('labels a day', () => {
    expect(dayLabel('2026-09-28')).toBe('Mon 28 Sept');
  });

  it('counts minutes waited, never negative', () => {
    const now = Date.parse('2026-09-27T10:30:00Z');
    expect(minutesWaiting('2026-09-27T10:12:30Z', now)).toBe(17);
    expect(minutesWaiting('2026-09-27T10:31:00Z', now)).toBe(0);
  });
});

describe('doctorsBookedOn (one visit per doctor per day)', () => {
  const mine = {
    upcoming: [
      { status: 'BOOKED', scheduledAt: '2026-09-28T04:30:00Z', doctor: { id: 'doc-booked' } }, // 10:00 IST on the 28th
      { status: 'CANCELLED', scheduledAt: '2026-09-28T05:00:00Z', doctor: { id: 'doc-cancelled' } },
    ],
    past: [
      { status: 'COMPLETED', scheduledAt: '2026-09-28T06:00:00Z', doctor: { id: 'doc-done' } },
      { status: 'BOOKED', scheduledAt: '2026-09-29T04:30:00Z', doctor: { id: 'doc-next-day' } },
    ],
  };

  it('returns doctors with a live visit on that clinic day, booked or completed', () => {
    expect([...doctorsBookedOn(mine, '2026-09-28')].sort()).toEqual(['doc-booked', 'doc-done']);
  });

  it('ignores cancelled visits and other days', () => {
    expect(doctorsBookedOn(mine, '2026-09-28').has('doc-cancelled')).toBe(false);
    expect([...doctorsBookedOn(mine, '2026-09-29')]).toEqual(['doc-next-day']);
    expect(doctorsBookedOn(mine, '2026-09-30').size).toBe(0);
  });

  it('handles a missing payload', () => {
    expect(doctorsBookedOn(undefined, '2026-09-28').size).toBe(0);
  });
});
