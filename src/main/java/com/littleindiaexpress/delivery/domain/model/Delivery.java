package com.littleindiaexpress.delivery.domain.model;

import com.littleindiaexpress.delivery.domain.exception.InvalidDeliveryStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Delivery {

    public static final int MAX_OTP_ATTEMPTS = 5;
    public static final int MAX_OTP_SENDS = 5;
    public static final Duration OTP_RESEND_COOLDOWN = Duration.ofSeconds(60);

    private final UUID id;
    private final UUID orderId;
    private final String orderNumber;
    private final UUID fulfilmentId;
    private final DeliveryAddress address;
    private final Long version;
    private final Instant createdAt;
    private final List<DeliveryAttempt> attempts;
    private DeliveryStatus status;
    private UUID driverUserId;
    private String driverName;
    private String failureReason;
    private Instant updatedAt;
    private Instant assignedAt;
    private Instant dispatchedAt;
    private Instant completedAt;
    private String codOtpHash;
    private Instant codOtpExpiresAt;
    private Instant codOtpVerifiedAt;
    private Instant codOtpSentAt;
    private int codOtpFailedAttempts;
    private OtpSend otpSend;

    private Delivery(
            UUID id,
            UUID orderId,
            String orderNumber,
            UUID fulfilmentId,
            DeliveryStatus status,
            DeliveryAddress address,
            UUID driverUserId,
            String driverName,
            String failureReason,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            Instant assignedAt,
            Instant dispatchedAt,
            Instant completedAt,
            String codOtpHash,
            Instant codOtpExpiresAt,
            Instant codOtpVerifiedAt,
            Instant codOtpSentAt,
            int codOtpFailedAttempts,
            OtpSend otpSend,
            List<DeliveryAttempt> attempts
    ) {
        this.id = id;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.fulfilmentId = fulfilmentId;
        this.status = status;
        this.address = address;
        this.driverUserId = driverUserId;
        this.driverName = driverName;
        this.failureReason = failureReason;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.assignedAt = assignedAt;
        this.dispatchedAt = dispatchedAt;
        this.completedAt = completedAt;
        this.codOtpHash = codOtpHash;
        this.codOtpExpiresAt = codOtpExpiresAt;
        this.codOtpVerifiedAt = codOtpVerifiedAt;
        this.codOtpSentAt = codOtpSentAt;
        this.codOtpFailedAttempts = Math.max(codOtpFailedAttempts, 0);
        this.otpSend = otpSend == null ? OtpSend.NONE : otpSend;
        this.attempts = new ArrayList<>(attempts);
    }

    public static Delivery create(
            UUID id,
            UUID orderId,
            String orderNumber,
            UUID fulfilmentId,
            DeliveryAddress address,
            Instant now
    ) {
        if (address == null || address.line1() == null || address.line1().isBlank()) {
            throw new InvalidDeliveryStateException("A delivery address is required");
        }
        return new Delivery(
                id,
                orderId,
                orderNumber,
                fulfilmentId,
                DeliveryStatus.PENDING_ASSIGNMENT,
                address,
                null,
                null,
                null,
                null,
                now,
                now,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                OtpSend.NONE,
                List.of()
        );
    }

    public static Delivery restore(
            UUID id,
            UUID orderId,
            String orderNumber,
            UUID fulfilmentId,
            DeliveryStatus status,
            DeliveryAddress address,
            UUID driverUserId,
            String driverName,
            String failureReason,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            Instant assignedAt,
            Instant dispatchedAt,
            Instant completedAt,
            String codOtpHash,
            Instant codOtpExpiresAt,
            Instant codOtpVerifiedAt,
            Instant codOtpSentAt,
            int codOtpFailedAttempts,
            OtpSend otpSend,
            List<DeliveryAttempt> attempts
    ) {
        return new Delivery(
                id, orderId, orderNumber, fulfilmentId, status, address, driverUserId, driverName, failureReason,
                version, createdAt, updatedAt, assignedAt, dispatchedAt, completedAt,
                codOtpHash, codOtpExpiresAt, codOtpVerifiedAt, codOtpSentAt, codOtpFailedAttempts, otpSend, attempts
        );
    }

    public void assign(UUID driverUser, String driver, Instant now) {
        if (status != DeliveryStatus.PENDING_ASSIGNMENT && status != DeliveryStatus.ASSIGNED) {
            throw new InvalidDeliveryStateException("A driver can be assigned only before the order goes out");
        }
        if (driverUser == null) {
            throw new InvalidDeliveryStateException("A driver account is required");
        }
        String name = driver == null ? "" : driver.trim();
        if (name.isBlank()) {
            throw new InvalidDeliveryStateException("A driver name is required");
        }
        driverUserId = driverUser;
        driverName = name;
        status = DeliveryStatus.ASSIGNED;
        assignedAt = now;
        updatedAt = now;
    }

    public void dispatch(Instant now) {
        if (status != DeliveryStatus.ASSIGNED) {
            throw new InvalidDeliveryStateException("Assign a driver before sending the order out");
        }
        status = DeliveryStatus.OUT_FOR_DELIVERY;
        dispatchedAt = now;
        updatedAt = now;
    }

    public void issueCodOtp(String hash, Instant expiresAt, Instant sentAt, Instant now) {
        if (status != DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new InvalidDeliveryStateException("OTP can only be issued while the order is out for delivery");
        }
        if (hash == null || hash.isBlank()) {
            throw new InvalidDeliveryStateException("OTP hash is required");
        }
        codOtpHash = hash;
        codOtpExpiresAt = expiresAt;
        codOtpSentAt = sentAt;
        codOtpVerifiedAt = null;
        codOtpFailedAttempts = 0;
        otpSend = new OtpSend(otpSend.count(), null, false);
        updatedAt = now;
    }

    /** Each resend costs a message and resets the wrong-code counter, so both the pace and the total are capped. */
    public void assertCanResendOtp(Instant now) {
        if (status != DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new InvalidDeliveryStateException("OTP can only be resent while the order is out for delivery");
        }
        if (otpSend.count() >= MAX_OTP_SENDS) {
            throw new InvalidDeliveryStateException(
                    "This order has reached its OTP limit. Ask the store to give the customer a code.");
        }
        Instant availableAt = otpResendAvailableAt();
        if (availableAt != null && availableAt.isAfter(now)) {
            long seconds = Math.max(Duration.between(now, availableAt).toSeconds(), 1);
            throw new InvalidDeliveryStateException("Wait " + seconds + " seconds before resending the OTP");
        }
    }

    public void recordOtpSend(String smsMessageId, boolean emailed) {
        otpSend = new OtpSend(otpSend.count() + 1, smsMessageId, emailed);
    }

    public Instant otpResendAvailableAt() {
        return codOtpSentAt == null ? null : codOtpSentAt.plus(OTP_RESEND_COOLDOWN);
    }

    public int otpResendsRemaining() {
        return Math.max(MAX_OTP_SENDS - otpSend.count(), 0);
    }

    public void verifyCodOtp(String presentedHash, Instant now) {
        if (status != DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new InvalidDeliveryStateException("OTP can only be verified while the order is out for delivery");
        }
        if (codOtpHash == null || codOtpHash.isBlank()) {
            throw new InvalidDeliveryStateException("No delivery OTP has been sent for this order yet");
        }
        if (codOtpExpiresAt == null || !codOtpExpiresAt.isAfter(now)) {
            throw new InvalidDeliveryStateException("The delivery OTP has expired. Resend a new code.");
        }
        if (codOtpFailedAttempts >= MAX_OTP_ATTEMPTS) {
            throw new InvalidDeliveryStateException("Too many incorrect OTP attempts. Resend a new code.");
        }
        if (presentedHash == null || !codOtpHash.equals(presentedHash)) {
            codOtpFailedAttempts += 1;
            updatedAt = now;
            if (codOtpFailedAttempts >= MAX_OTP_ATTEMPTS) {
                throw new InvalidDeliveryStateException("Too many incorrect OTP attempts. Resend a new code.");
            }
            throw new InvalidDeliveryStateException("That delivery OTP is incorrect");
        }
        codOtpVerifiedAt = now;
        updatedAt = now;
    }

    public int otpAttemptsRemaining() {
        return Math.max(MAX_OTP_ATTEMPTS - codOtpFailedAttempts, 0);
    }

    public boolean hasActiveCodOtp(Instant now) {
        return codOtpHash != null
                && !codOtpHash.isBlank()
                && codOtpExpiresAt != null
                && codOtpExpiresAt.isAfter(now)
                && codOtpVerifiedAt == null;
    }

    public DeliveryAttempt complete(Instant now) {
        if (status != DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new InvalidDeliveryStateException("Mark the order out for delivery before completing it");
        }
        status = DeliveryStatus.DELIVERED;
        completedAt = now;
        updatedAt = now;
        DeliveryAttempt attempt = new DeliveryAttempt(UUID.randomUUID(), DeliveryStatus.DELIVERED, null, now);
        attempts.add(attempt);
        return attempt;
    }

    public DeliveryAttempt fail(String reason, Instant now) {
        if (status != DeliveryStatus.OUT_FOR_DELIVERY && status != DeliveryStatus.ASSIGNED) {
            throw new InvalidDeliveryStateException("Only an assigned or out-for-delivery stop can fail");
        }
        String why = reason == null || reason.isBlank() ? "Delivery failed" : reason.trim();
        status = DeliveryStatus.FAILED;
        failureReason = why;
        completedAt = now;
        updatedAt = now;
        DeliveryAttempt attempt = new DeliveryAttempt(UUID.randomUUID(), DeliveryStatus.FAILED, why, now);
        attempts.add(attempt);
        return attempt;
    }

    public UUID id() {
        return id;
    }

    public UUID orderId() {
        return orderId;
    }

    public String orderNumber() {
        return orderNumber;
    }

    public UUID fulfilmentId() {
        return fulfilmentId;
    }

    public DeliveryStatus status() {
        return status;
    }

    public DeliveryAddress address() {
        return address;
    }

    public UUID driverUserId() {
        return driverUserId;
    }

    public String driverName() {
        return driverName;
    }

    public String failureReason() {
        return failureReason;
    }

    public Long version() {
        return version;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public Instant assignedAt() {
        return assignedAt;
    }

    public Instant dispatchedAt() {
        return dispatchedAt;
    }

    public Instant completedAt() {
        return completedAt;
    }

    public String codOtpHash() {
        return codOtpHash;
    }

    public Instant codOtpExpiresAt() {
        return codOtpExpiresAt;
    }

    public Instant codOtpVerifiedAt() {
        return codOtpVerifiedAt;
    }

    public Instant codOtpSentAt() {
        return codOtpSentAt;
    }

    public int codOtpFailedAttempts() {
        return codOtpFailedAttempts;
    }

    public OtpSend otpSend() {
        return otpSend;
    }

    public List<DeliveryAttempt> attempts() {
        return List.copyOf(attempts);
    }
}
