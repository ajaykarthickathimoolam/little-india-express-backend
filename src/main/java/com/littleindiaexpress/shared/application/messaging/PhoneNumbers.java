package com.littleindiaexpress.shared.application.messaging;

public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    public static String normalize(String phone, String defaultCountryCode) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String trimmed = phone.trim();
        boolean international = trimmed.startsWith("+");
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.isBlank()) {
            return null;
        }
        if (international) {
            return "+" + digits;
        }
        String country = defaultCountryCode == null ? "" : defaultCountryCode.replaceAll("\\D", "");
        if (!country.isBlank() && !digits.startsWith(country)) {
            return "+" + country + digits;
        }
        return country.isBlank() ? digits : "+" + digits;
    }
}
