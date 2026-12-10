package com.littleindiaexpress.pricing.infrastructure.persistence.repository;

import com.littleindiaexpress.pricing.infrastructure.persistence.entity.VariantPriceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VariantPriceJpaRepository extends JpaRepository<VariantPriceEntity, UUID> {

    Optional<VariantPriceEntity> findByPriceListIdAndVariantIdAndEffectiveToIsNull(UUID priceListId, UUID variantId);

    List<VariantPriceEntity> findByPriceListIdAndVariantIdInAndEffectiveToIsNull(UUID priceListId, Collection<UUID> variantIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update VariantPriceEntity price
               set price.effectiveTo = :effectiveTo
             where price.id = :id
               and price.effectiveTo is null
            """)
    int close(@Param("id") UUID id, @Param("effectiveTo") Instant effectiveTo);
}
