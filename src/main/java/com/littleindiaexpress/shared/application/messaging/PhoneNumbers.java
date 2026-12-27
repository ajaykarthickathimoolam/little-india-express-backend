package com.littleindiaexpress.shared.application.messaging;

public final class PhoneNumbers {

    private static final int MIN_INTERNATIONAL_DIGITS = 8;
    private static final int MAX_INTERNATIONAL_DIGITS = 15;
    private static final int NATIONAL_DIGITS = 10;

    private PhoneNumbers() {
    }

    /**
     * Converts a typed phone number to E.164.
     *
     * @param defaultCountryCode calling code for numbers typed without one. North American codes may include
     *                           the area code (Bermuda is 1441), so 7-digit local numbers resolve too.
     * @return the E.164 number, or null when the input is blank or cannot be a real number
     */
    public static String normalize(String phone, String defaultCountryCode) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        String digits = trimmed.replaceAll("\\D", "");
        if (trimmed.startsWith("+")) {
            return international(digits);
        }
        String country = defaultCountryCode == null ? "" : defaultCountryCode.replaceAll("\\D", "");
        if (country.isEmpty()) {
            return null;
        }
        if (country.startsWith("1")) {
            return northAmerican(digits, country);
        }
        if (digits.startsWith(country) && digits.length() > NATIONAL_DIGITS) {
            return international(digits);
        }
        return international(country + digits.replaceFirst("^0+", ""));
    }

    private static String northAmerican(String digits, String country) {
        return switch (digits.length()) {
            case 7 -> country.length() == 4 ? "+" + country + digits : null;
            case 10 -> international("1" + digits);
            case 11 -> digits.startsWith("1") ? international(digits) : null;
            default -> null;
        };
    }

    private static String international(String digits) {
        if (digits.startsWith("0")
                || digits.length() < MIN_INTERNATIONAL_DIGITS
                || digits.length() > MAX_INTERNATIONAL_DIGITS) {
            return null;
        }
        if (digits.startsWith("1") && digits.length() != 11) {
            return null;
        }
        return "+" + digits;
    }
}
