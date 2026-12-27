package com.littleindiaexpress.delivery.infrastructure.persistence.entity;

import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "delivery", name = "deliveries")
public class DeliveryEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "order_number", nullable = false, length = 20)
    private String orderNumber;

    @Column(name = "fulfilment_id", nullable = false, unique = true)
    private UUID fulfilmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private DeliveryStatus status;

    @Column(name = "driver_user_id")
    private UUID driverUserId;

    @Column(name = "driver_name", length = 120)
    private String driverName;

    @Column(name = "recipient_name", nullable = false, length = 120)
    private String recipientName;

    @Column(name = "recipient_phone", length = 32)
    private String recipientPhone;

    @Column(name = "address_line1", nullable = false, length = 160)
    private String addressLine1;

    @Column(name = "address_line2", length = 160)
    private String addressLine2;

    @Column(name = "address_city", nullable = false, length = 80)
    private String addressCity;

    @Column(name = "address_region", nullable = false, length = 80)
    private String addressRegion;

    @Column(name = "address_postal_code", nullable = false, length = 20)
    private String addressPostalCode;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cod_otp_hash", length = 128)
    private String codOtpHash;

    @Column(name = "cod_otp_expires_at")
    private Instant codOtpExpiresAt;

    @Column(name = "cod_otp_verified_at")
    private Instant codOtpVerifiedAt;

    @Column(name = "cod_otp_sent_at")
    private Instant codOtpSentAt;

    @Column(name = "cod_otp_failed_attempts", nullable = false)
    private int codOtpFailedAttempts;

    @Column(name = "otp_send_count", nullable = false)
    private int otpSendCount;

    @Column(name = "otp_sms_message_id", length = 64)
    private String otpSmsMessageId;

    @Column(name = "otp_emailed", nullable = false)
    private boolean otpEmailed;

    protected DeliveryEntity() {
    }

    public DeliveryEntity(
            UUID id,
            UUID orderId,
            String orderNumber,
            UUID fulfilmentId,
            DeliveryStatus status,
            UUID driverUserId,
            String driverName,
            String recipientName,
            String recipientPhone,
            String addressLine1,
            String addressLine2,
            String addressCity,
            String addressRegion,
            String addressPostalCode,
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
            int codOtpFailedAttempts
    ) {
        this.id = id;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.fulfilmentId = fulfilmentId;
        this.status = status;
        this.driverUserId = driverUserId;
        this.driverName = driverName;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.addressLine1 = addressLine1;
        this.addressLine2 = addressLine2;
        this.addressCity = addressCity;
        this.addressRegion = addressRegion;
        this.addressPostalCode = addressPostalCode;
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
        this.codOtpFailedAttempts = codOtpFailedAttempts;
    }

    public void apply(
            DeliveryStatus status,
            UUID driverUserId,
            String driverName,
            String failureReason,
            Instant updatedAt,
            Instant assignedAt,
            Instant dispatchedAt,
            Instant completedAt,
            String codOtpHash,
            Instant codOtpExpiresAt,
            Instant codOtpVerifiedAt,
            Instant codOtpSentAt,
            int codOtpFailedAttempts
    ) {
        this.status = status;
        this.driverUserId = driverUserId;
        this.driverName = driverName;
        this.failureReason = failureReason;
        this.updatedAt = updatedAt;
        this.assignedAt = assignedAt;
        this.dispatchedAt = dispatchedAt;
        this.completedAt = completedAt;
        this.codOtpHash = codOtpHash;
        this.codOtpExpiresAt = codOtpExpiresAt;
        this.codOtpVerifiedAt = codOtpVerifiedAt;
        this.codOtpSentAt = codOtpSentAt;
        this.codOtpFailedAttempts = codOtpFailedAttempts;
    }

    public void applyOtpSend(int otpSendCount, String otpSmsMessageId, boolean otpEmailed) {
        this.otpSendCount = otpSendCount;
        this.otpSmsMessageId = otpSmsMessageId;
        this.otpEmailed = otpEmailed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public UUID getFulfilmentId() {
        return fulfilmentId;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public UUID getDriverUserId() {
        return driverUserId;
    }

    public String getDriverName() {
        return driverName;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public String getAddressCity() {
        return addressCity;
    }

    public String getAddressRegion() {
        return addressRegion;
    }

    public String getAddressPostalCode() {
        return addressPostalCode;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getDispatchedAt() {
        return dispatchedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getCodOtpHash() {
        return codOtpHash;
    }

    public Instant getCodOtpExpiresAt() {
        return codOtpExpiresAt;
    }

    public Instant getCodOtpVerifiedAt() {
        return codOtpVerifiedAt;
    }

    public Instant getCodOtpSentAt() {
        return codOtpSentAt;
    }

    public int getCodOtpFailedAttempts() {
        return codOtpFailedAttempts;
    }

    public int getOtpSendCount() {
        return otpSendCount;
    }

    public String getOtpSmsMessageId() {
        return otpSmsMessageId;
    }

    public boolean isOtpEmailed() {
        return otpEmailed;
    }
}
