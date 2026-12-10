package com.littleindiaexpress.inventory.infrastructure.persistence.repository;

import com.littleindiaexpress.inventory.infrastructure.persistence.entity.StockItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockItemJpaRepository extends JpaRepository<StockItemEntity, UUID> {

    Optional<StockItemEntity> findByVariantId(UUID variantId);

    List<StockItemEntity> findByVariantIdIn(Collection<UUID> variantIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE inventory.stock_items
               SET reserved_quantity = reserved_quantity + :quantity,
                   version = version + 1,
                   updated_at = :updatedAt
             WHERE variant_id = :variantId
               AND (on_hand_quantity - reserved_quantity - safety_stock_quantity) >= :quantity
            """, nativeQuery = true)
    int reserveIfAvailable(
            @Param("variantId") UUID variantId,
            @Param("quantity") int quantity,
            @Param("updatedAt") Instant updatedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE inventory.stock_items
               SET reserved_quantity = reserved_quantity - :quantity,
                   version = version + 1,
                   updated_at = :updatedAt
             WHERE variant_id = :variantId
               AND reserved_quantity >= :quantity
            """, nativeQuery = true)
    int releaseReserved(
            @Param("variantId") UUID variantId,
            @Param("quantity") int quantity,
            @Param("updatedAt") Instant updatedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE inventory.stock_items
               SET on_hand_quantity = on_hand_quantity - :quantity,
                   reserved_quantity = reserved_quantity - :quantity,
                   version = version + 1,
                   updated_at = :updatedAt
             WHERE variant_id = :variantId
               AND on_hand_quantity >= :quantity
               AND reserved_quantity >= :quantity
               AND (on_hand_quantity - :quantity - (reserved_quantity - :quantity) - safety_stock_quantity) >= 0
            """, nativeQuery = true)
    int consumeReserved(
            @Param("variantId") UUID variantId,
            @Param("quantity") int quantity,
            @Param("updatedAt") Instant updatedAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE inventory.stock_items
               SET on_hand_quantity = on_hand_quantity + :quantity,
                   safety_stock_quantity = :safetyStock,
                   version = version + 1,
                   updated_at = :updatedAt
             WHERE variant_id = :variantId
               AND (on_hand_quantity + :quantity - reserved_quantity - :safetyStock) >= 0
            """, nativeQuery = true)
    int addOnHand(
            @Param("variantId") UUID variantId,
            @Param("quantity") int quantity,
            @Param("safetyStock") int safetyStock,
            @Param("updatedAt") Instant updatedAt
    );
}
