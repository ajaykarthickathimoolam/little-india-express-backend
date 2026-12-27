package com.littleindiaexpress.notification.infrastructure.persistence.repository;

import com.littleindiaexpress.notification.infrastructure.persistence.entity.NotificationEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, UUID> {

    Optional<NotificationEntity> findBySourceEventIdAndChannel(UUID sourceEventId, String channel);

    List<NotificationEntity> findAllByOrderByCreatedAtDesc(Limit limit);
}
