package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodCollectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CodCollectionJpaRepository extends JpaRepository<CodCollectionEntity, UUID> {

    Optional<CodCollectionEntity> findByPaymentId(UUID paymentId);

    List<CodCollectionEntity> findByPaymentIdIn(Collection<UUID> paymentIds);
}
