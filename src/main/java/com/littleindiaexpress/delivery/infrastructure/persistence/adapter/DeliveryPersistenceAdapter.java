package com.littleindiaexpress.delivery.infrastructure.persistence.adapter;

import com.littleindiaexpress.delivery.application.port.out.DeliveryRepository;
import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAddress;
import com.littleindiaexpress.delivery.domain.model.DeliveryAttempt;
import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import com.littleindiaexpress.delivery.domain.model.OtpSend;
import com.littleindiaexpress.delivery.infrastructure.persistence.entity.DeliveryAttemptEntity;
import com.littleindiaexpress.delivery.infrastructure.persistence.entity.DeliveryEntity;
import com.littleindiaexpress.delivery.infrastructure.persistence.repository.DeliveryAttemptJpaRepository;
import com.littleindiaexpress.delivery.infrastructure.persistence.repository.DeliveryJpaRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class DeliveryPersistenceAdapter implements DeliveryRepository {

    private final DeliveryJpaRepository deliveries;
    private final DeliveryAttemptJpaRepository attempts;

    public DeliveryPersistenceAdapter(DeliveryJpaRepository deliveries, DeliveryAttemptJpaRepository attempts) {
        this.deliveries = deliveries;
        this.attempts = attempts;
    }

    @Override
    public void insert(Delivery delivery) {
        deliveries.save(toEntity(delivery));
    }

    @Override
    public void update(Delivery delivery) {
        DeliveryEntity entity = deliveries.findById(delivery.id())
                .orElseThrow(() -> new IllegalStateException("Delivery " + delivery.id() + " disappeared"));
        if (!entity.getVersion().equals(delivery.version())) {
            throw new OptimisticLockingFailureException("Delivery " + delivery.id() + " was changed by someone else");
        }
        entity.apply(
                delivery.status(),
                delivery.driverUserId(),
                delivery.driverName(),
                delivery.failureReason(),
                delivery.updatedAt(),
                delivery.assignedAt(),
                delivery.dispatchedAt(),
                delivery.completedAt(),
                delivery.codOtpHash(),
                delivery.codOtpExpiresAt(),
                delivery.codOtpVerifiedAt(),
                delivery.codOtpSentAt(),
                delivery.codOtpFailedAttempts()
        );
        applyOtpSend(entity, delivery.otpSend());
        deliveries.flush();
    }

    @Override
    public void appendAttempt(UUID deliveryId, DeliveryAttempt attempt) {
        attempts.save(new DeliveryAttemptEntity(
                attempt.id(),
                deliveryId,
                attempt.outcome(),
                attempt.note(),
                attempt.attemptedAt()
        ));
    }

    @Override
    public Optional<Delivery> findById(UUID deliveryId) {
        return deliveries.findById(deliveryId).map(entity -> withAttempts(List.of(entity)).get(0));
    }

    @Override
    public Optional<Delivery> findByOrderId(UUID orderId) {
        return deliveries.findByOrderId(orderId).map(entity -> withAttempts(List.of(entity)).get(0));
    }

    @Override
    public Optional<Delivery> findByFulfilmentId(UUID fulfilmentId) {
        return deliveries.findByFulfilmentId(fulfilmentId).map(entity -> withAttempts(List.of(entity)).get(0));
    }

    @Override
    public List<Delivery> findRecent(DeliveryStatus status, int limit) {
        List<DeliveryEntity> entities = status == null
                ? deliveries.findAllByOrderByUpdatedAtDesc(Limit.of(limit))
                : deliveries.findByStatusOrderByUpdatedAtDesc(status, Limit.of(limit));
        return withAttempts(entities);
    }

    @Override
    public List<Delivery> findRecentForDriver(UUID driverUserId, DeliveryStatus status, int limit) {
        List<DeliveryEntity> entities = status == null
                ? deliveries.findByDriverUserIdOrderByUpdatedAtDesc(driverUserId, Limit.of(limit))
                : deliveries.findByDriverUserIdAndStatusOrderByUpdatedAtDesc(driverUserId, status, Limit.of(limit));
        return withAttempts(entities);
    }

    private List<Delivery> withAttempts(List<DeliveryEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<DeliveryAttempt>> byDelivery = attempts
                .findByDeliveryIdInOrderByAttemptedAtAsc(entities.stream().map(DeliveryEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(
                        DeliveryAttemptEntity::getDeliveryId,
                        Collectors.mapping(this::toDomain, Collectors.toList())
                ));
        return entities.stream()
                .map(entity -> toDomain(entity, byDelivery.getOrDefault(entity.getId(), List.of())))
                .toList();
    }

    private DeliveryEntity toEntity(Delivery delivery) {
        DeliveryAddress address = delivery.address();
        DeliveryEntity entity = new DeliveryEntity(
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.fulfilmentId(),
                delivery.status(),
                delivery.driverUserId(),
                delivery.driverName(),
                address.recipientName(),
                address.phone(),
                address.line1(),
                address.line2(),
                address.city(),
                address.region(),
                address.postalCode(),
                delivery.failureReason(),
                delivery.version(),
                delivery.createdAt(),
                delivery.updatedAt(),
                delivery.assignedAt(),
                delivery.dispatchedAt(),
                delivery.completedAt(),
                delivery.codOtpHash(),
                delivery.codOtpExpiresAt(),
                delivery.codOtpVerifiedAt(),
                delivery.codOtpSentAt(),
                delivery.codOtpFailedAttempts()
        );
        applyOtpSend(entity, delivery.otpSend());
        return entity;
    }

    private static void applyOtpSend(DeliveryEntity entity, OtpSend send) {
        entity.applyOtpSend(send.count(), send.smsMessageId(), send.emailed());
    }

    private Delivery toDomain(DeliveryEntity entity, List<DeliveryAttempt> deliveryAttempts) {
        return Delivery.restore(
                entity.getId(),
                entity.getOrderId(),
                entity.getOrderNumber(),
                entity.getFulfilmentId(),
                entity.getStatus(),
                new DeliveryAddress(
                        entity.getRecipientName(),
                        entity.getRecipientPhone(),
                        entity.getAddressLine1(),
                        entity.getAddressLine2(),
                        entity.getAddressCity(),
                        entity.getAddressRegion(),
                        entity.getAddressPostalCode()
                ),
                entity.getDriverUserId(),
                entity.getDriverName(),
                entity.getFailureReason(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getAssignedAt(),
                entity.getDispatchedAt(),
                entity.getCompletedAt(),
                entity.getCodOtpHash(),
                entity.getCodOtpExpiresAt(),
                entity.getCodOtpVerifiedAt(),
                entity.getCodOtpSentAt(),
                entity.getCodOtpFailedAttempts(),
                new OtpSend(entity.getOtpSendCount(), entity.getOtpSmsMessageId(), entity.isOtpEmailed()),
                deliveryAttempts
        );
    }

    private DeliveryAttempt toDomain(DeliveryAttemptEntity entity) {
        return new DeliveryAttempt(entity.getId(), entity.getOutcome(), entity.getNote(), entity.getAttemptedAt());
    }
}
