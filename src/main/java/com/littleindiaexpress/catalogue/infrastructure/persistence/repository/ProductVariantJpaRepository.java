package com.littleindiaexpress.catalogue.infrastructure.persistence.repository;

import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ProductVariantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductVariantJpaRepository extends JpaRepository<ProductVariantEntity, UUID> {

    List<ProductVariantEntity> findByProductIdInOrderByCreatedAtAsc(Collection<UUID> productIds);

    Optional<ProductVariantEntity> findBySku(String sku);

    boolean existsBySku(String sku);
}
