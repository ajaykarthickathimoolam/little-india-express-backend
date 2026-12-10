package com.littleindiaexpress.delivery.infrastructure.persistence.repository;

import com.littleindiaexpress.delivery.infrastructure.persistence.entity.DeliveryAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DeliveryAttemptJpaRepository extends JpaRepository<DeliveryAttemptEntity, UUID> {

    List<DeliveryAttemptEntity> findByDeliveryIdInOrderByAttemptedAtAsc(Collection<UUID> deliveryIds);
}
