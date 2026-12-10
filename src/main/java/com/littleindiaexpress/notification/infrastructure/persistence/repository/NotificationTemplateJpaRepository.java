package com.littleindiaexpress.notification.infrastructure.persistence.repository;

import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationTemplateJpaRepository extends JpaRepository<NotificationTemplateEntity, UUID> {

    Optional<NotificationTemplateEntity> findByEventTypeAndActiveTrue(String eventType);
}
