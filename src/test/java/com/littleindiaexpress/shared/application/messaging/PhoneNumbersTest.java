package com.littleindiaexpress.shared.application.messaging;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumbersTest {

    private static final String BERMUDA = "1441";

    @Test
    void resolvesEveryWayBermudaNumbersAreTyped() {
        assertThat(PhoneNumbers.normalize("555-0100", BERMUDA)).isEqualTo("+14415550100");
        assertThat(PhoneNumbers.normalize("441 555 0100", BERMUDA)).isEqualTo("+14415550100");
        assertThat(PhoneNumbers.normalize("1 (441) 555-0100", BERMUDA)).isEqualTo("+14415550100");
        assertThat(PhoneNumbers.normalize("+1 441 555 0100", BERMUDA)).isEqualTo("+14415550100");
    }

    @Test
    void keepsOtherCountriesWhenTheCodeIsTyped() {
        assertThat(PhoneNumbers.normalize("+44 20 7946 0958", BERMUDA)).isEqualTo("+442079460958");
        assertThat(PhoneNumbers.normalize("212 555 0100", BERMUDA)).isEqualTo("+12125550100");
    }

    @Test
    void addsNonNorthAmericanDefaultCode() {
        assertThat(PhoneNumbers.normalize("9198765432", "91")).isEqualTo("+919198765432");
        assertThat(PhoneNumbers.normalize("919198765432", "91")).isEqualTo("+919198765432");
        assertThat(PhoneNumbers.normalize("09198765432", "91")).isEqualTo("+919198765432");
    }

    @Test
    void rejectsNumbersThatCannotBeReal() {
        assertThat(PhoneNumbers.normalize(null, BERMUDA)).isNull();
        assertThat(PhoneNumbers.normalize(" ", BERMUDA)).isNull();
        assertThat(PhoneNumbers.normalize("call me", BERMUDA)).isNull();
        assertThat(PhoneNumbers.normalize("55501", BERMUDA)).isNull();
        assertThat(PhoneNumbers.normalize("+1 555 0100", BERMUDA)).isNull();
        assertThat(PhoneNumbers.normalize("555-0100", "1")).isNull();
        assertThat(PhoneNumbers.normalize("4415550100", "")).isNull();
    }
}
