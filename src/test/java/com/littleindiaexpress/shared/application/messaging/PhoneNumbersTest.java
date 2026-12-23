package com.littleindiaexpress.shared.application.messaging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumbersTest {

    @Test
    void keepsInternationalNumbersAndAddsDefaultCountryCode() {
        assertThat(PhoneNumbers.normalize("+1 (555) 0100", "1")).isEqualTo("+15550100");
        assertThat(PhoneNumbers.normalize("5550100123", "1")).isEqualTo("+15550100123");
        assertThat(PhoneNumbers.normalize(" ", "1")).isNull();
    }
}
