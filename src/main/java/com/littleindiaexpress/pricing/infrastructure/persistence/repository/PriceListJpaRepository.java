package com.littleindiaexpress.pricing.infrastructure.persistence.repository;

import com.littleindiaexpress.pricing.infrastructure.persistence.entity.PriceListEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PriceListJpaRepository extends JpaRepository<PriceListEntity, UUID> {

    Optional<PriceListEntity> findByCode(String code);
}
