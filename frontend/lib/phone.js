/** Indian mobile: 10 digits starting with 6-9, with an optional +91/91 country code. */
export const INDIAN_MOBILE = /^(?:(?:\+91[ -]?|91[ -]?)?[6-9][0-9]{4}[ -]?[0-9]{5})$/;

export function validateIndianMobile(value, { optional = false } = {}) {
  const phone = value.trim();
  if (optional && !phone) return null;
  return INDIAN_MOBILE.test(phone) ? null : 'Enter a valid 10-digit Indian mobile number';
}
