package com.littleindiaexpress.delivery.infrastructure.persistence.repository;

import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import com.littleindiaexpress.delivery.infrastructure.persistence.entity.DeliveryEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliveryJpaRepository extends JpaRepository<DeliveryEntity, UUID> {

    Optional<DeliveryEntity> findByOrderId(UUID orderId);

    Optional<DeliveryEntity> findByFulfilmentId(UUID fulfilmentId);

    List<DeliveryEntity> findAllByOrderByUpdatedAtDesc(Limit limit);

    List<DeliveryEntity> findByStatusOrderByUpdatedAtDesc(DeliveryStatus status, Limit limit);

    List<DeliveryEntity> findByDriverUserIdOrderByUpdatedAtDesc(UUID driverUserId, Limit limit);

    List<DeliveryEntity> findByDriverUserIdAndStatusOrderByUpdatedAtDesc(
            UUID driverUserId,
            DeliveryStatus status,
            Limit limit
    );
}
