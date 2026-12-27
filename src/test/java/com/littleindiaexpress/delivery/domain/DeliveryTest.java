package com.littleindiaexpress.delivery.domain;

import com.littleindiaexpress.delivery.domain.exception.InvalidDeliveryStateException;
import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAddress;
import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import com.littleindiaexpress.delivery.domain.model.OtpSend;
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

    @Test
    void locksOtpAfterRepeatedMissesUntilResend() {
        Delivery delivery = open();
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW.plusSeconds(30));
        delivery.issueCodOtp(
                DeliveryOtpHasher.hash(delivery.id(), "123456"),
                NOW.plusSeconds(900),
                NOW.plusSeconds(30),
                NOW.plusSeconds(30)
        );

        for (int attempt = 0; attempt < Delivery.MAX_OTP_ATTEMPTS - 1; attempt++) {
            assertThatThrownBy(() -> delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), "000000"), NOW.plusSeconds(60)))
                    .isInstanceOf(InvalidDeliveryStateException.class)
                    .hasMessageContaining("incorrect");
        }
        assertThatThrownBy(() -> delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), "000000"), NOW.plusSeconds(60)))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("Too many incorrect OTP attempts");
        assertThatThrownBy(() -> delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), "123456"), NOW.plusSeconds(60)))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("Too many incorrect OTP attempts");

        delivery.issueCodOtp(
                DeliveryOtpHasher.hash(delivery.id(), "654321"),
                NOW.plusSeconds(960),
                NOW.plusSeconds(90),
                NOW.plusSeconds(90)
        );
        delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), "654321"), NOW.plusSeconds(100));
        assertThat(delivery.otpAttemptsRemaining()).isEqualTo(Delivery.MAX_OTP_ATTEMPTS);
    }

    @Test
    void limitsHowFastAndHowOftenOtpIsResent() {
        Delivery delivery = open();
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW);
        Instant sentAt = NOW;
        for (int send = 0; send < Delivery.MAX_OTP_SENDS; send++) {
            delivery.assertCanResendOtp(sentAt);
            delivery.issueCodOtp("hash", sentAt.plusSeconds(900), sentAt, sentAt);
            delivery.recordOtpSend("SM" + send, true);

            Instant tooSoon = sentAt.plusSeconds(20);
            if (send < Delivery.MAX_OTP_SENDS - 1) {
                assertThatThrownBy(() -> delivery.assertCanResendOtp(tooSoon))
                        .isInstanceOf(InvalidDeliveryStateException.class)
                        .hasMessageContaining("Wait 40 seconds");
            }
            sentAt = sentAt.plus(Delivery.OTP_RESEND_COOLDOWN);
        }

        Instant afterLimit = sentAt;
        assertThat(delivery.otpResendsRemaining()).isZero();
        assertThatThrownBy(() -> delivery.assertCanResendOtp(afterLimit))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("OTP limit");
    }

    @Test
    void newCodeForgetsHowThePreviousOneWasSent() {
        Delivery delivery = open();
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW);
        delivery.issueCodOtp("hash", NOW.plusSeconds(900), NOW, NOW);
        delivery.recordOtpSend("SM1", true);

        delivery.issueCodOtp("other", NOW.plusSeconds(900), NOW, NOW);

        assertThat(delivery.otpSend()).isEqualTo(new OtpSend(1, null, false));
    }

    @Test
    void cannotReassignAfterDispatch() {
        Delivery delivery = open();
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW.plusSeconds(30));
        assertThatThrownBy(() -> delivery.assign(UUID.randomUUID(), "Driver1", NOW.plusSeconds(40)))
                .isInstanceOf(InvalidDeliveryStateException.class)
                .hasMessageContaining("before the order goes out");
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
