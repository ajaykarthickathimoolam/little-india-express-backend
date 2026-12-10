package com.littleindiaexpress.notification.infrastructure.persistence.repository;

import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface NotificationAttemptJpaRepository extends JpaRepository<NotificationAttemptEntity, UUID> {

    List<NotificationAttemptEntity> findByNotificationIdIn(Collection<UUID> notificationIds);
}
