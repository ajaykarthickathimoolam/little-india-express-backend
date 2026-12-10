package com.littleindiaexpress.fulfilment.infrastructure.persistence.repository;

import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;
import com.littleindiaexpress.fulfilment.infrastructure.persistence.entity.FulfilmentEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FulfilmentJpaRepository extends JpaRepository<FulfilmentEntity, UUID> {

    Optional<FulfilmentEntity> findByOrderId(UUID orderId);

    List<FulfilmentEntity> findAllByOrderByUpdatedAtDesc(Limit limit);

    List<FulfilmentEntity> findByStatusOrderByUpdatedAtDesc(FulfilmentStatus status, Limit limit);
}
