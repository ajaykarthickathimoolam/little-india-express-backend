package com.littleindiaexpress.notification.infrastructure.persistence.adapter;

import com.littleindiaexpress.notification.application.port.out.NotificationRepository;
import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationAttempt;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;
import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationAttemptEntity;
import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationEntity;
import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationTemplateEntity;
import com.littleindiaexpress.notification.infrastructure.persistence.repository.NotificationAttemptJpaRepository;
import com.littleindiaexpress.notification.infrastructure.persistence.repository.NotificationJpaRepository;
import com.littleindiaexpress.notification.infrastructure.persistence.repository.NotificationTemplateJpaRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class NotificationPersistenceAdapter implements NotificationRepository {

    private final NotificationTemplateJpaRepository templates;
    private final NotificationJpaRepository notifications;
    private final NotificationAttemptJpaRepository attempts;

    public NotificationPersistenceAdapter(
            NotificationTemplateJpaRepository templates,
            NotificationJpaRepository notifications,
            NotificationAttemptJpaRepository attempts
    ) {
        this.templates = templates;
        this.notifications = notifications;
        this.attempts = attempts;
    }

    @Override
    public List<NotificationTemplate> findActiveTemplatesByEventType(String eventType) {
        return templates.findByEventTypeAndActiveTrue(eventType).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Notification> findBySourceEventIdAndChannel(UUID sourceEventId, String channel) {
        return notifications.findBySourceEventIdAndChannel(sourceEventId, channel)
                .map(entity -> withAttempts(List.of(entity)).get(0));
    }

    @Override
    public void insert(Notification notification) {
        notifications.save(toEntity(notification));
    }

    @Override
    public void update(Notification notification) {
        NotificationEntity entity = notifications.findById(notification.id())
                .orElseThrow(() -> new IllegalStateException("Notification " + notification.id() + " disappeared"));
        entity.apply(notification.status(), notification.updatedAt());
        notifications.flush();
    }

    @Override
    public void insertAttempt(UUID notificationId, NotificationAttempt attempt) {
        attempts.save(new NotificationAttemptEntity(
                attempt.id(),
                notificationId,
                attempt.outcome(),
                attempt.detail(),
                attempt.attemptedAt()
        ));
    }

    @Override
    public List<Notification> findRecent(int limit) {
        return withAttempts(notifications.findAllByOrderByCreatedAtDesc(Limit.of(limit)));
    }

    private List<Notification> withAttempts(List<NotificationEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = entities.stream().map(NotificationEntity::getId).toList();
        Map<UUID, NotificationAttempt> latest = attempts.findByNotificationIdIn(ids).stream()
                .collect(Collectors.groupingBy(NotificationAttemptEntity::getNotificationId))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .max(Comparator.comparing(NotificationAttemptEntity::getAttemptedAt))
                                .map(this::toDomain)
                                .orElse(null)
                ));
        return entities.stream()
                .map(entity -> toDomain(entity, latest.get(entity.getId())))
                .toList();
    }

    private NotificationEntity toEntity(Notification notification) {
        return new NotificationEntity(
                notification.id(),
                notification.sourceEventId(),
                notification.eventType(),
                notification.templateCode(),
                notification.channel(),
                notification.recipient(),
                notification.subject(),
                notification.body(),
                notification.status(),
                notification.orderId(),
                notification.orderNumber(),
                notification.createdAt(),
                notification.updatedAt()
        );
    }

    private NotificationTemplate toDomain(NotificationTemplateEntity entity) {
        return new NotificationTemplate(
                entity.getId(),
                entity.getCode(),
                entity.getEventType(),
                entity.getChannel(),
                entity.getSubjectTemplate(),
                entity.getBodyTemplate(),
                entity.isActive()
        );
    }

    private Notification toDomain(NotificationEntity entity, NotificationAttempt attempt) {
        return Notification.restore(
                entity.getId(),
                entity.getSourceEventId(),
                entity.getEventType(),
                entity.getTemplateCode(),
                entity.getChannel(),
                entity.getRecipient(),
                entity.getSubject(),
                entity.getBody(),
                entity.getStatus(),
                entity.getOrderId(),
                entity.getOrderNumber(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                attempt
        );
    }

    private NotificationAttempt toDomain(NotificationAttemptEntity entity) {
        return new NotificationAttempt(
                entity.getId(),
                entity.getOutcome(),
                entity.getDetail(),
                entity.getAttemptedAt()
        );
    }
}
