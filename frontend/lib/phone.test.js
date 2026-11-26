import { describe, expect, it } from 'vitest';
import { validateIndianMobile } from './phone';

describe('Indian mobile validation', () => {
  it.each(['9876543210', '98765 43210', '+91 98765 43210', '91-98765-43210'])(
    'accepts %s',
    (phone) => expect(validateIndianMobile(phone)).toBeNull(),
  );

  it.each(['1234567890', '9876543', '98765abcde', '+1 9876543210', '98765 4321'])('rejects %s', (phone) =>
    expect(validateIndianMobile(phone)).toBe('Enter a valid 10-digit Indian mobile number'),
  );

  it('allows an empty optional emergency number only', () => {
    expect(validateIndianMobile('', { optional: true })).toBeNull();
    expect(validateIndianMobile('')).not.toBeNull();
  });
});
