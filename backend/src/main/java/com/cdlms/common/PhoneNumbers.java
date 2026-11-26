package com.cdlms.common;

/** Shared validation rules for Indian mobile numbers used by patient forms. */
public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    /**
     * Ten-digit Indian mobile number starting with 6-9. The country code (+91 or 91), one space or
     * hyphen after it, and one separator between the two five-digit groups are optional.
     * Empty text is allowed here so optional fields work; required fields also use {@code @NotBlank}.
     */
    public static final String INDIAN_MOBILE_REGEX =
            "^(?:(?:\\+91[ -]?|91[ -]?)?[6-9][0-9]{4}[ -]?[0-9]{5})?$";
}
