package com.littleindiaexpress.delivery.domain;

import com.littleindiaexpress.delivery.domain.exception.InvalidDeliveryStateException;
import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAddress;
import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import com.littleindiaexpress.delivery.domain.policy.DeliveryOtpHasher;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeliveryTest {

    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");

    @Test
    void assignDispatchAndComplete() {
        Delivery delivery = open();
        UUID driverId = UUID.randomUUID();
        delivery.assign(driverId, "Ravi Kumar", NOW);
        delivery.dispatch(NOW.plusSeconds(30));
        delivery.complete(NOW.plusSeconds(90));

        assertThat(delivery.status()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(delivery.driverUserId()).isEqualTo(driverId);
        assertThat(delivery.driverName()).isEqualTo("Ravi Kumar");
        assertThat(delivery.attempts()).hasSize(1);
    }

    @Test
    void cannotDispatchWithoutADriver() {
        Delivery delivery = open();
        assertThatThrownBy(() -> delivery.dispatch(NOW))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("Assign a driver");
    }

    @Test
    void verifiesCodOtpBeforeComplete() {
        Delivery delivery = open();
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW.plusSeconds(30));
        String code = "123456";
        delivery.issueCodOtp(
                DeliveryOtpHasher.hash(delivery.id(), code),
                NOW.plusSeconds(900),
                NOW.plusSeconds(30),
                NOW.plusSeconds(30)
        );

        assertThatThrownBy(() -> delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), "000000"), NOW.plusSeconds(60)))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("incorrect");

        delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), code), NOW.plusSeconds(60));
        assertThat(delivery.codOtpVerifiedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    private Delivery open() {
        return Delivery.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "LIE-100010",
                UUID.randomUUID(),
                new DeliveryAddress("Asha", "555", "12 Spice Lane", null, "Austin", "TX", "78701"),
                NOW
        );
    }
}
