package com.littleindiaexpress.notification.application.port.out;

import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationAttempt;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {

    Optional<NotificationTemplate> findActiveTemplateByEventType(String eventType);

    Optional<Notification> findBySourceEventId(UUID sourceEventId);

    void insert(Notification notification);

    void update(Notification notification);

    void insertAttempt(UUID notificationId, NotificationAttempt attempt);

    List<Notification> findRecent(int limit);
}
