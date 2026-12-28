package com.littleindiaexpress.delivery.application.service;

import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.dto.DeliverySummaryResponse;
import com.littleindiaexpress.delivery.application.dto.OtpStatusResponse;
import com.littleindiaexpress.delivery.application.dto.TrackingResponse;
import com.littleindiaexpress.delivery.application.port.in.FindDeliveryUseCase;
import com.littleindiaexpress.delivery.application.port.in.ManageDeliveryUseCase;
import com.littleindiaexpress.delivery.application.port.in.TrackOrderUseCase;
import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import com.littleindiaexpress.delivery.application.port.out.DeliveryRepository;
import com.littleindiaexpress.delivery.domain.event.DeliveryAssigned;
import com.littleindiaexpress.delivery.domain.event.DeliveryCompleted;
import com.littleindiaexpress.delivery.domain.event.DeliveryDispatched;
import com.littleindiaexpress.delivery.domain.event.DeliveryFailed;
import com.littleindiaexpress.delivery.domain.exception.InvalidDeliveryStateException;
import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAddress;
import com.littleindiaexpress.delivery.domain.model.DeliveryAttempt;
import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import com.littleindiaexpress.delivery.domain.model.OtpSend;
import com.littleindiaexpress.delivery.domain.policy.DeliveryOtpHasher;
import com.littleindiaexpress.fulfilment.application.port.in.FindFulfilmentUseCase;
import com.littleindiaexpress.identity.application.port.in.DeliveryDriverSummary;
import com.littleindiaexpress.identity.application.port.in.FindDeliveryDriversUseCase;
import com.littleindiaexpress.fulfilment.application.port.in.FulfilmentSnapshot;
import com.littleindiaexpress.inventory.application.port.in.ManageReservationUseCase;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.payment.application.port.in.PaymentResponse;
import com.littleindiaexpress.payment.application.port.in.CreatePaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.GetPaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.RecordCodCollectionUseCase;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class DeliveryApplicationService implements ManageDeliveryUseCase, TrackOrderUseCase, FindDeliveryUseCase {

    private static final Logger log = LoggerFactory.getLogger(DeliveryApplicationService.class);
    private static final Duration COD_OTP_TTL = Duration.ofMinutes(15);

    private final DeliveryRepository deliveries;
    private final FindFulfilmentUseCase fulfilments;
    private final FindOrderUseCase orders;
    private final RecordCodCollectionUseCase codCollections;
    private final GetPaymentUseCase payments;
    private final CreatePaymentUseCase paymentCreator;
    private final FindCustomerContactUseCase customers;
    private final ManageReservationUseCase reservations;
    private final FindDeliveryDriversUseCase drivers;
    private final DeliveryOtpSender otpSender;
    private final OutboxWriter outboxWriter;
    private final Clock clock;
    private final TransactionTemplate failedOtpTx;

    public DeliveryApplicationService(
            DeliveryRepository deliveries,
            FindFulfilmentUseCase fulfilments,
            FindOrderUseCase orders,
            RecordCodCollectionUseCase codCollections,
            GetPaymentUseCase payments,
            CreatePaymentUseCase paymentCreator,
            FindCustomerContactUseCase customers,
            ManageReservationUseCase reservations,
            FindDeliveryDriversUseCase drivers,
            DeliveryOtpSender otpSender,
            OutboxWriter outboxWriter,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.deliveries = deliveries;
        this.fulfilments = fulfilments;
        this.orders = orders;
        this.codCollections = codCollections;
        this.payments = payments;
        this.paymentCreator = paymentCreator;
        this.customers = customers;
        this.reservations = reservations;
        this.drivers = drivers;
        this.otpSender = otpSender;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
        this.failedOtpTx = new TransactionTemplate(transactionManager);
        this.failedOtpTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    @Transactional
    public DeliveryResponse createFromFulfilment(UUID fulfilmentId) {
        Optional<Delivery> existing = deliveries.findByFulfilmentId(fulfilmentId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        FulfilmentSnapshot fulfilment = fulfilments.findById(fulfilmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Fulfilment " + fulfilmentId + " was not found"));
        if (!fulfilment.readyForDispatch()) {
            throw new InvalidDeliveryStateException(
                    "Fulfilment for " + fulfilment.orderNumber() + " is not ready for dispatch");
        }
        OrderSnapshot order = orders.findOrder(fulfilment.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order " + fulfilment.orderId() + " was not found"));
        if (order.isCancelled()) {
            throw new InvalidDeliveryStateException("Order " + order.orderNumber() + " was cancelled");
        }
        OrderSnapshot.Delivery shipTo = order.delivery();
        Delivery delivery = Delivery.create(
                UUID.randomUUID(),
                order.orderId(),
                order.orderNumber(),
                fulfilment.fulfilmentId(),
                new DeliveryAddress(
                        shipTo.recipientName(),
                        shipTo.phone(),
                        shipTo.line1(),
                        shipTo.line2(),
                        shipTo.city(),
                        shipTo.region(),
                        shipTo.postalCode()
                ),
                clock.instant()
        );
        deliveries.insert(delivery);
        ensurePayment(order.orderId());
        return toResponse(delivery);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliverySummaryResponse> list(String status, UUID driverUserId, int limit) {
        DeliveryStatus parsed = parseStatus(status);
        List<Delivery> rows = driverUserId == null
                ? deliveries.findRecent(parsed, limit)
                : deliveries.findRecentForDriver(driverUserId, parsed, limit);
        return rows.stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryDriverSummary> listDrivers() {
        return drivers.listDrivers();
    }

    @Override
    @Transactional
    public DeliveryResponse get(UUID deliveryId) {
        Delivery delivery = require(deliveryId);
        ensurePayment(delivery.orderId());
        return toResponse(delivery);
    }

    @Override
    @Transactional
    public DeliveryResponse assign(UUID deliveryId, UUID driverUserId) {
        Delivery delivery = require(deliveryId);
        DeliveryDriverSummary driver = drivers.requireDriver(driverUserId);
        delivery.assign(driver.userId(), driver.displayName(), clock.instant());
        deliveries.update(delivery);
        outboxWriter.append(DeliveryAssigned.of(delivery), "Delivery", delivery.id().toString());
        return toResponse(delivery);
    }

    @Override
    @Transactional
    public DeliveryResponse dispatch(UUID deliveryId) {
        Delivery delivery = require(deliveryId);
        Instant now = clock.instant();
        delivery.dispatch(now);
        ensurePayment(delivery.orderId());
        issueAndSendHandoverOtp(delivery, now);
        deliveries.update(delivery);
        outboxWriter.append(DeliveryDispatched.of(delivery), "Delivery", delivery.id().toString());
        return toResponse(delivery);
    }

    @Override
    @Transactional
    public DeliveryResponse complete(UUID deliveryId, String otp, boolean cashCollected, UUID collectedBy) {
        Delivery delivery = require(deliveryId);
        Instant now = clock.instant();
        PaymentResponse payment = ensurePayment(delivery.orderId());
        boolean cod = isCod(payment);

        if (delivery.codOtpHash() == null || delivery.codOtpHash().isBlank()) {
            issueAndSendHandoverOtp(delivery, now);
            deliveries.update(delivery);
            return toResponse(delivery);
        }
        String code = otp == null ? "" : otp.trim();
        if (!code.matches("\\d{6}")) {
            throw new InvalidDeliveryStateException("Enter the 6-digit delivery OTP from the customer");
        }
        try {
            delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), code), now);
        } catch (InvalidDeliveryStateException exception) {
            persistFailedOtpAttempt(delivery);
            throw exception;
        }

        if (cod && !cashCollected) {
            throw new InvalidDeliveryStateException(
                    "Confirm cash was collected from the customer before marking this COD order delivered"
            );
        }

        DeliveryAttempt attempt = delivery.complete(now);
        deliveries.update(delivery);
        deliveries.appendAttempt(delivery.id(), attempt);
        outboxWriter.append(DeliveryCompleted.of(delivery), "Delivery", delivery.id().toString());
        if (cod) {
            try {
                codCollections.recordCollection(delivery.orderId(), delivery.id(), collectedBy);
            } catch (RuntimeException exception) {
                throw new BusinessException(
                        "COD_COLLECTION_FAILED",
                        "Could not record COD cash for " + delivery.orderNumber() + ": " + exception.getMessage()
                );
            }
        }
        try {
            settleStock(delivery.orderId(), true, "Delivered " + delivery.orderNumber());
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    "STOCK_CONSUME_FAILED",
                    "Delivery was marked complete but stock consume failed: " + exception.getMessage()
            );
        }
        return toResponse(delivery);
    }

    @Override
    @Transactional
    public DeliveryResponse resendCodOtp(UUID deliveryId) {
        Delivery delivery = require(deliveryId);
        Instant now = clock.instant();
        delivery.assertCanResendOtp(now);
        issueAndSendHandoverOtp(delivery, now);
        deliveries.update(delivery);
        return toResponse(delivery);
    }

    @Override
    @Transactional
    public DeliveryResponse issueOtpForStore(UUID deliveryId, UUID issuedBy) {
        Delivery delivery = require(deliveryId);
        String code = issueHandoverOtp(delivery, clock.instant());
        deliveries.update(delivery);
        log.warn("Store user {} issued a handover OTP by hand for order {}", issuedBy, delivery.orderNumber());
        return toResponse(delivery, code);
    }

    @Override
    public OtpStatusResponse otpStatus(UUID deliveryId) {
        OtpSend send = require(deliveryId).otpSend();
        String sms = send.smsSent() ? otpSender.smsStatus(send.smsMessageId()).name() : "NOT_SENT";
        return new OtpStatusResponse(sms, send.emailed());
    }

    @Override
    @Transactional
    public DeliveryResponse fail(UUID deliveryId, String reason) {
        Delivery delivery = require(deliveryId);
        DeliveryAttempt attempt = delivery.fail(reason, clock.instant());
        deliveries.update(delivery);
        deliveries.appendAttempt(delivery.id(), attempt);
        outboxWriter.append(DeliveryFailed.of(delivery), "Delivery", delivery.id().toString());
        settleStock(delivery.orderId(), false, "Delivery failed: " + reason);
        return toResponse(delivery);
    }

    private void issueAndSendHandoverOtp(Delivery delivery, Instant now) {
        CustomerContact contact = customers.findByCustomerId(requireOrder(delivery.orderId()).customerId())
                .orElseThrow(() -> new InvalidDeliveryStateException(
                        "Customer contact is missing for order " + delivery.orderNumber()));
        String phone = firstNonBlank(delivery.address().phone(), contact.phone());
        String email = contact.email();
        if ((phone == null || phone.isBlank()) && (email == null || email.isBlank())) {
            throw new InvalidDeliveryStateException(
                    "Delivery needs the customer phone (preferred) or email to send the handover OTP for order "
                            + delivery.orderNumber());
        }
        String code = issueHandoverOtp(delivery, now);
        DeliveryOtpSender.OtpDeliveryResult sent = otpSender.deliver(
                phone,
                email,
                contact.fullName() == null || contact.fullName().isBlank()
                        ? delivery.address().recipientName()
                        : contact.fullName(),
                delivery.orderNumber(),
                code
        );
        delivery.recordOtpSend(sent.smsMessageId(), sent.emailed());
    }

    private static String issueHandoverOtp(Delivery delivery, Instant now) {
        String code = DeliveryOtpHasher.generateCode();
        delivery.issueCodOtp(DeliveryOtpHasher.hash(delivery.id(), code), now.plus(COD_OTP_TTL), now, now);
        return code;
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }

    private void settleStock(UUID orderId, boolean consumed, String reason) {
        OrderSnapshot order = requireOrder(orderId);
        for (OrderSnapshot.Line line : order.lines()) {
            if (line.reservationId() == null) {
                continue;
            }
            if (consumed) {
                reservations.consume(line.reservationId(), reason);
            } else {
                reservations.release(line.reservationId(), reason);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public TrackingResponse track(UUID userId, UUID orderId) {
        OrderSnapshot order = orders.findOrder(orderId)
                .filter(snapshot -> snapshot.userId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
        Optional<FulfilmentSnapshot> fulfilment = fulfilments.findByOrderId(orderId);
        Optional<Delivery> delivery = deliveries.findByOrderId(orderId);
        return toTracking(order, fulfilment.orElse(null), delivery.orElse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeliverySnapshot> findByOrderId(UUID orderId) {
        return deliveries.findByOrderId(orderId)
                .map(delivery -> new DeliverySnapshot(
                        delivery.id(),
                        delivery.orderId(),
                        delivery.status().name(),
                        delivery.driverName()
                ));
    }

    private boolean isCod(UUID orderId) {
        return payments.findByOrderId(orderId).map(this::isCod).orElse(false);
    }

    private boolean isCod(PaymentResponse payment) {
        return payment != null && "COD".equalsIgnoreCase(payment.method());
    }

    /**
     * Older orders were placed before payments were wired. Create a COD payment from the order
     * so delivery can show "Pay by" and record door collection.
     */
    private PaymentResponse ensurePayment(UUID orderId) {
        Optional<PaymentResponse> existing = payments.findByOrderId(orderId);
        if (existing.isPresent()) {
            return existing.get();
        }
        OrderSnapshot order = requireOrder(orderId);
        return paymentCreator.createForOrder(
                order.orderId(),
                order.orderNumber(),
                order.totalMinor(),
                order.currency(),
                order.delivery().region(),
                "COD"
        );
    }

    private OrderSnapshot requireOrder(UUID orderId) {
        return orders.findOrder(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
    }

    private Delivery require(UUID deliveryId) {
        return deliveries.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery " + deliveryId + " was not found"));
    }

    private static DeliveryStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return DeliveryStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("INVALID_STATUS_FILTER", "Unknown delivery status " + status);
        }
    }

    private DeliverySummaryResponse toSummary(Delivery delivery) {
        Optional<PaymentResponse> payment = payments.findByOrderId(delivery.orderId());
        return new DeliverySummaryResponse(
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.status().name(),
                delivery.driverUserId(),
                delivery.driverName(),
                delivery.address().recipientName(),
                delivery.address().phone(),
                delivery.address().line1(),
                delivery.address().city(),
                payment.map(PaymentResponse::method).orElse(null),
                payment.map(PaymentResponse::amountDueMinor).orElse(null),
                payment.map(PaymentResponse::currency).orElse(null),
                delivery.updatedAt()
        );
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        return toResponse(delivery, null);
    }

    private DeliveryResponse toResponse(Delivery delivery, String storeOtpCode) {
        Optional<PaymentResponse> payment = payments.findByOrderId(delivery.orderId());
        boolean cod = payment.map(item -> "COD".equalsIgnoreCase(item.method())).orElse(false);
        DeliveryAddress address = delivery.address();
        List<DeliveryResponse.Line> lines = orders.findOrder(delivery.orderId())
                .map(order -> order.lines().stream()
                        .map(line -> new DeliveryResponse.Line(
                                line.productName(),
                                line.variantLabel(),
                                line.sku(),
                                line.quantity()
                        ))
                        .toList())
                .orElseGet(List::of);
        return new DeliveryResponse(
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.fulfilmentId(),
                delivery.status().name(),
                delivery.driverUserId(),
                delivery.driverName(),
                delivery.failureReason(),
                payment.map(PaymentResponse::method).orElse(null),
                payment.map(PaymentResponse::amountDueMinor).orElse(null),
                payment.map(PaymentResponse::currency).orElse(null),
                true,
                cod,
                delivery.codOtpSentAt() != null,
                delivery.otpSend().emailed(),
                delivery.otpSend().smsSent(),
                delivery.otpAttemptsRemaining(),
                delivery.otpResendsRemaining(),
                delivery.otpResendAvailableAt(),
                storeOtpCode,
                delivery.codOtpExpiresAt(),
                delivery.createdAt(),
                delivery.updatedAt(),
                delivery.assignedAt(),
                delivery.dispatchedAt(),
                delivery.completedAt(),
                new DeliveryResponse.Address(
                        address.recipientName(),
                        address.phone(),
                        address.line1(),
                        address.line2(),
                        address.city(),
                        address.region(),
                        address.postalCode()
                ),
                lines,
                delivery.attempts().stream()
                        .map(attempt -> new DeliveryResponse.Attempt(
                                attempt.outcome().name(),
                                attempt.note(),
                                attempt.attemptedAt()
                        ))
                        .toList()
        );
    }

    private void persistFailedOtpAttempt(Delivery delivery) {
        failedOtpTx.executeWithoutResult(status -> deliveries.update(delivery));
    }

    private TrackingResponse toTracking(OrderSnapshot order, FulfilmentSnapshot fulfilment, Delivery delivery) {
        OrderSnapshot.Delivery shipTo = order.delivery();
        return new TrackingResponse(
                order.orderId(),
                order.orderNumber(),
                order.status(),
                fulfilment == null ? null : fulfilment.status(),
                delivery == null ? null : delivery.status().name(),
                delivery == null ? null : delivery.driverName(),
                currentStep(order, fulfilment, delivery),
                new TrackingResponse.Address(
                        shipTo.recipientName(),
                        shipTo.line1(),
                        shipTo.line2(),
                        shipTo.city(),
                        shipTo.region(),
                        shipTo.postalCode()
                ),
                buildTimeline(order, fulfilment, delivery)
        );
    }

    private static List<TrackingResponse.Step> buildTimeline(
            OrderSnapshot order,
            FulfilmentSnapshot fulfilment,
            Delivery delivery
    ) {
        String fulfilmentStatus = fulfilment == null ? null : fulfilment.status();
        String deliveryStatus = delivery == null ? null : delivery.status().name();
        Instant assignedAt = delivery == null ? null : delivery.assignedAt();
        Instant dispatchedAt = delivery == null ? null : delivery.dispatchedAt();
        Instant completedAt = delivery == null ? null : delivery.completedAt();

        boolean confirmed = order.isConfirmed() || fulfilment != null || delivery != null;
        boolean started = fulfilmentStatus != null;
        boolean picked = fulfilmentStatus != null && List.of("PICKED", "PACKED", "READY_FOR_DISPATCH").contains(fulfilmentStatus);
        boolean packed = fulfilmentStatus != null && List.of("PACKED", "READY_FOR_DISPATCH").contains(fulfilmentStatus);
        boolean ready = "READY_FOR_DISPATCH".equals(fulfilmentStatus) || delivery != null;
        boolean assigned = deliveryStatus != null && !deliveryStatus.equals("PENDING_ASSIGNMENT");
        boolean out = deliveryStatus != null && List.of("OUT_FOR_DELIVERY", "DELIVERED", "FAILED").contains(deliveryStatus);
        boolean delivered = "DELIVERED".equals(deliveryStatus);
        boolean failed = "FAILED".equals(deliveryStatus);

        List<TrackingResponse.Step> steps = new ArrayList<>();
        steps.add(step("PLACED", "Order placed", null, true));
        steps.add(step("CONFIRMED", "Store confirmed", null, confirmed));
        steps.add(step("PICKING", "Picking started", null, started));
        steps.add(step("PICKED", "Items picked", null, picked));
        steps.add(step("PACKED", "Packed", null, packed));
        steps.add(step("READY", "Ready for dispatch", null, ready));
        steps.add(step("ASSIGNED", "Driver assigned", assignedAt, assigned));
        steps.add(step("OUT", "Out for delivery", dispatchedAt, out));
        if (failed) {
            steps.add(step("FAILED", "Delivery failed", completedAt, true));
        } else {
            steps.add(step("DELIVERED", "Delivered", completedAt, delivered));
        }
        return steps;
    }

    private static String currentStep(OrderSnapshot order, FulfilmentSnapshot fulfilment, Delivery delivery) {
        if (order.isCancelled()) {
            return "CANCELLED";
        }
        if (delivery != null) {
            return switch (delivery.status()) {
                case DELIVERED -> "DELIVERED";
                case FAILED -> "FAILED";
                case OUT_FOR_DELIVERY -> "OUT_FOR_DELIVERY";
                case ASSIGNED -> "ASSIGNED";
                case PENDING_ASSIGNMENT -> "READY_FOR_DISPATCH";
            };
        }
        if (fulfilment != null) {
            return fulfilment.status();
        }
        return order.status();
    }

    private static TrackingResponse.Step step(String code, String label, Instant at, boolean done) {
        return new TrackingResponse.Step(code, label, at, done);
    }
}
