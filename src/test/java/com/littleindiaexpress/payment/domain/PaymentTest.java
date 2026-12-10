package com.littleindiaexpress.payment.domain;

import com.littleindiaexpress.payment.domain.exception.CodNotAllowedException;
import com.littleindiaexpress.payment.domain.exception.InvalidPaymentStateException;
import com.littleindiaexpress.payment.domain.model.CodPolicy;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.payment.domain.model.PaymentMethod;
import com.littleindiaexpress.payment.domain.model.PaymentStatus;
import com.littleindiaexpress.payment.domain.policy.CodEligibilityPolicy;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    private static final Instant NOW = Instant.parse("2026-12-09T18:00:00Z");
    private final CodEligibilityPolicy eligibility = new CodEligibilityPolicy();

    @Test
    void codEligibleWithinCapAndRegion() {
        CodPolicy policy = CodPolicy.of(UUID.randomUUID(), "DEFAULT", 20000, "TX,NJ", "USD", true);
        assertThat(eligibility.isEligible(policy, Money.usd(15000), "TX")).isTrue();
        assertThat(eligibility.denialReason(policy, Money.usd(25000), "TX")).contains("$200.00");
        assertThatThrownBy(() -> eligibility.assertEligible(policy, Money.usd(1000), "CA"))
                .isInstanceOf(CodNotAllowedException.class)
                .hasMessageContaining("CA");
    }

    @Test
    void onlineStubAuthorizesImmediately() {
        Payment payment = due(PaymentMethod.ONLINE);
        payment.authorizeOnlineStub(NOW);
        assertThat(payment.status()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(payment.latestAttempt().outcome()).isEqualTo("SUCCEEDED");
    }

    @Test
    void codCollectHandOverAndReconcile() {
        Payment payment = due(PaymentMethod.COD);
        UUID deliveryId = UUID.randomUUID();
        payment.recordCodCollection(deliveryId, UUID.randomUUID(), NOW);
        assertThat(payment.status()).isEqualTo(PaymentStatus.COLLECTED_PENDING_RECONCILIATION);

        payment.handOver(UUID.randomUUID(), "Finance desk", NOW.plusSeconds(60));
        payment.reconcile(payment.amountDue().amountMinor(), null, UUID.randomUUID(), NOW.plusSeconds(120));

        assertThat(payment.status()).isEqualTo(PaymentStatus.RECONCILED);
        assertThat(payment.reconciliation().outcome()).isEqualTo("MATCHED");
    }

    @Test
    void rejectDoubleCollectionAsNoOpAndBlockReconcileWithoutHandover() {
        Payment payment = due(PaymentMethod.COD);
        UUID deliveryId = UUID.randomUUID();
        var first = payment.recordCodCollection(deliveryId, null, NOW);
        var second = payment.recordCodCollection(UUID.randomUUID(), null, NOW.plusSeconds(5));
        assertThat(second.id()).isEqualTo(first.id());

        assertThatThrownBy(() -> payment.reconcile(payment.amountDue().amountMinor(), null, UUID.randomUUID(), NOW))
                .isInstanceOf(InvalidPaymentStateException.class)
                .hasMessageContaining("Hand the cash");
    }

    @Test
    void shortReconcileRequiresNote() {
        Payment payment = due(PaymentMethod.COD);
        payment.recordCodCollection(UUID.randomUUID(), null, NOW);
        payment.handOver(UUID.randomUUID(), "Till", NOW);
        assertThatThrownBy(() -> payment.reconcile(100, null, UUID.randomUUID(), NOW))
                .isInstanceOf(InvalidPaymentStateException.class)
                .hasMessageContaining("note");
        payment.reconcile(100, "Driver short by a dollar", UUID.randomUUID(), NOW);
        assertThat(payment.status()).isEqualTo(PaymentStatus.DISCREPANCY);
    }

    private static Payment due(PaymentMethod method) {
        return Payment.createDue(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "LIE-100099",
                method,
                Money.usd(2599),
                "TX",
                NOW
        );
    }
}
