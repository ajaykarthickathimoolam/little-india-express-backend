package com.littleindiaexpress.inventory.infrastructure.persistence.repository;

import com.littleindiaexpress.inventory.infrastructure.persistence.entity.StockReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockReservationJpaRepository extends JpaRepository<StockReservationEntity, UUID> {

    Optional<StockReservationEntity> findByIdempotencyKey(String idempotencyKey);

    @Query(value = """
            SELECT * FROM inventory.stock_reservations
             WHERE status = 'ACTIVE' AND expires_at <= :now
             ORDER BY expires_at
             LIMIT :limit
            """, nativeQuery = true)
    List<StockReservationEntity> findActiveExpiredBefore(@Param("now") Instant now, @Param("limit") int limit);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE inventory.stock_reservations
               SET status = :to,
                   status_changed_at = :at
             WHERE id = :id
               AND status IN (:from)
            """, nativeQuery = true)
    int transition(
            @Param("id") UUID id,
            @Param("from") Collection<String> from,
            @Param("to") String to,
            @Param("at") Instant at
    );
}
