package com.littleindiaexpress.payment.application.service;

import com.littleindiaexpress.payment.application.port.in.CodEligibilityResponse;
import com.littleindiaexpress.payment.application.port.in.PaymentResponse;
import com.littleindiaexpress.payment.application.port.in.CheckCodEligibilityUseCase;
import com.littleindiaexpress.payment.application.port.in.CreatePaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.GetPaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.ManageCodUseCase;
import com.littleindiaexpress.payment.application.port.in.RecordCodCollectionUseCase;
import com.littleindiaexpress.payment.application.port.out.PaymentRepository;
import com.littleindiaexpress.payment.domain.event.CodCashHandedOver;
import com.littleindiaexpress.payment.domain.event.CodCollectionRecorded;
import com.littleindiaexpress.payment.domain.event.CodReconciled;
import com.littleindiaexpress.payment.domain.event.PaymentAuthorized;
import com.littleindiaexpress.payment.domain.event.PaymentCreated;
import com.littleindiaexpress.payment.domain.exception.InvalidPaymentStateException;
import com.littleindiaexpress.payment.domain.model.CashHandover;
import com.littleindiaexpress.payment.domain.model.CodCollection;
import com.littleindiaexpress.payment.domain.model.CodPolicy;
import com.littleindiaexpress.payment.domain.model.CodReconciliation;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.payment.domain.model.PaymentAttempt;
import com.littleindiaexpress.payment.domain.model.PaymentMethod;
import com.littleindiaexpress.payment.domain.model.PaymentStatus;
import com.littleindiaexpress.payment.domain.policy.CodEligibilityPolicy;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.domain.Money;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentApplicationService implements CheckCodEligibilityUseCase, CreatePaymentUseCase,
        RecordCodCollectionUseCase, GetPaymentUseCase, ManageCodUseCase {

    private static final String DEFAULT_POLICY = "DEFAULT";

    private final PaymentRepository payments;
    private final OutboxWriter outboxWriter;
    private final Clock clock;
    private final CodEligibilityPolicy eligibility = new CodEligibilityPolicy();

    public PaymentApplicationService(
            PaymentRepository payments,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.payments = payments;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CodEligibilityResponse check(long amountMinor, String region) {
        CodPolicy policy = requirePolicy();
        Money total = Money.usd(Math.max(amountMinor, 0));
        String reason = eligibility.denialReason(policy, total, region);
        return new CodEligibilityResponse(reason == null, reason, policy.maxOrderMinor());
    }

    @Override
    @Transactional
    public PaymentResponse createForOrder(
            UUID orderId,
            String orderNumber,
            long amountMinor,
            String currency,
            String region,
            String method
    ) {
        Optional<Payment> existing = payments.findByOrderId(orderId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        PaymentMethod paymentMethod = parseMethod(method);
        Money amountDue = new Money(amountMinor, currency == null || currency.isBlank() ? "USD" : currency);
        String deliveryRegion = region == null ? "" : region;
        if (paymentMethod == PaymentMethod.COD) {
            eligibility.assertEligible(requirePolicy(), amountDue, deliveryRegion);
        }
        Payment payment = Payment.createDue(
                UUID.randomUUID(),
                orderId,
                orderNumber,
                paymentMethod,
                amountDue,
                deliveryRegion,
                clock.instant()
        );
        PaymentAttempt attempt = null;
        if (paymentMethod == PaymentMethod.ONLINE) {
            attempt = payment.authorizeOnlineStub(clock.instant());
        }
        payments.insert(payment);
        outboxWriter.append(PaymentCreated.of(payment), "Payment", payment.id().toString());
        if (attempt != null) {
            payments.insertAttempt(payment.id(), attempt);
            outboxWriter.append(PaymentAuthorized.of(payment), "Payment", payment.id().toString());
        }
        return toResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse recordCollection(UUID orderId, UUID deliveryId, UUID collectedBy) {
        Payment payment = payments.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment for order " + orderId));
        if (!payment.isCod()) {
            return toResponse(payment);
        }
        boolean already = payment.collection() != null;
        CodCollection collection = payment.recordCodCollection(deliveryId, collectedBy, clock.instant());
        if (!already) {
            payments.update(payment);
            payments.insertCollection(payment.id(), collection);
            outboxWriter.append(CodCollectionRecorded.of(payment, collection), "Payment", payment.id().toString());
        }
        return toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentResponse> findByOrderId(UUID orderId) {
        return payments.findByOrderId(orderId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse get(UUID paymentId) {
        return toResponse(require(paymentId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> list(String status, int limit) {
        return payments.findRecent(parseStatus(status), limit).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public PaymentResponse handOver(UUID paymentId, UUID staffUserId, String receivedBy) {
        Payment payment = require(paymentId);
        boolean already = payment.handover() != null;
        CashHandover handover = payment.handOver(staffUserId, receivedBy, clock.instant());
        if (!already) {
            payments.update(payment);
            payments.insertHandover(payment.id(), handover);
            outboxWriter.append(CodCashHandedOver.of(payment, handover), "Payment", payment.id().toString());
        }
        return toResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse reconcile(UUID paymentId, UUID staffUserId, long actualMinor, String note) {
        Payment payment = require(paymentId);
        boolean already = payment.reconciliation() != null;
        CodReconciliation reconciliation = payment.reconcile(actualMinor, note, staffUserId, clock.instant());
        if (!already) {
            payments.update(payment);
            payments.insertReconciliation(payment.id(), reconciliation);
            outboxWriter.append(CodReconciled.of(payment, reconciliation), "Payment", payment.id().toString());
        }
        return toResponse(payment);
    }

    private Payment require(UUID paymentId) {
        return payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment " + paymentId + " was not found"));
    }

    private CodPolicy requirePolicy() {
        return payments.findActivePolicy(DEFAULT_POLICY)
                .orElseThrow(() -> new IllegalStateException("COD policy " + DEFAULT_POLICY + " is not seeded"));
    }

    private static PaymentMethod parseMethod(String method) {
        if (method == null || method.isBlank()) {
            throw new InvalidPaymentStateException("Choose COD or ONLINE");
        }
        try {
            return PaymentMethod.valueOf(method.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidPaymentStateException("Unknown payment method " + method);
        }
    }

    private static PaymentStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return PaymentStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("INVALID_STATUS_FILTER", "Unknown payment status " + status);
        }
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.id(),
                payment.orderId(),
                payment.orderNumber(),
                payment.method().name(),
                payment.status().name(),
                payment.amountDue().amountMinor(),
                payment.amountCollected() == null ? null : payment.amountCollected().amountMinor(),
                payment.amountDue().currency(),
                payment.region(),
                payment.createdAt(),
                payment.updatedAt(),
                payment.handover() != null,
                payment.reconciliation() == null ? null : payment.reconciliation().outcome(),
                payment.reconciliation() == null ? null : payment.reconciliation().note()
        );
    }
}
