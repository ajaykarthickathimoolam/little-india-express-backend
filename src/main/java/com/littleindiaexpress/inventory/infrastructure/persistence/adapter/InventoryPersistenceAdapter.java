package com.littleindiaexpress.inventory.infrastructure.persistence.adapter;

import com.littleindiaexpress.inventory.application.port.out.InventoryRepository;
import com.littleindiaexpress.inventory.application.port.out.MovementRepository;
import com.littleindiaexpress.inventory.application.port.out.ReservationRepository;
import com.littleindiaexpress.inventory.domain.model.InventoryItem;
import com.littleindiaexpress.inventory.domain.model.InventoryItemId;
import com.littleindiaexpress.inventory.domain.model.InventoryMovement;
import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.ReservationId;
import com.littleindiaexpress.inventory.domain.model.ReservationStatus;
import com.littleindiaexpress.inventory.domain.model.StockReservation;
import com.littleindiaexpress.inventory.domain.model.VariantId;
import com.littleindiaexpress.inventory.infrastructure.persistence.entity.StockItemEntity;
import com.littleindiaexpress.inventory.infrastructure.persistence.entity.StockMovementEntity;
import com.littleindiaexpress.inventory.infrastructure.persistence.entity.StockReservationEntity;
import com.littleindiaexpress.inventory.infrastructure.persistence.repository.StockItemJpaRepository;
import com.littleindiaexpress.inventory.infrastructure.persistence.repository.StockMovementJpaRepository;
import com.littleindiaexpress.inventory.infrastructure.persistence.repository.StockReservationJpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public class InventoryPersistenceAdapter implements InventoryRepository, ReservationRepository, MovementRepository {

    private final StockItemJpaRepository stockItems;
    private final StockReservationJpaRepository reservations;
    private final StockMovementJpaRepository movements;

    public InventoryPersistenceAdapter(
            StockItemJpaRepository stockItems,
            StockReservationJpaRepository reservations,
            StockMovementJpaRepository movements
    ) {
        this.stockItems = stockItems;
        this.reservations = reservations;
        this.movements = movements;
    }

    @Override
    public Optional<InventoryItem> findByVariantId(VariantId variantId) {
        return stockItems.findByVariantId(variantId.value()).map(this::toDomain);
    }

    @Override
    public List<InventoryItem> findByVariantIds(Collection<UUID> variantIds) {
        return stockItems.findByVariantIdIn(variantIds).stream().map(this::toDomain).toList();
    }

    @Override
    public void save(InventoryItem item, Instant occurredAt) {
        stockItems.save(new StockItemEntity(
                item.id().value(),
                item.variantId().value(),
                item.onHand().value(),
                item.reserved().value(),
                item.safetyStock().value(),
                occurredAt
        ));
    }

    @Override
    public boolean reserveIfAvailable(VariantId variantId, Quantity quantity, Instant updatedAt) {
        return stockItems.reserveIfAvailable(variantId.value(), quantity.value(), updatedAt) == 1;
    }

    @Override
    public boolean releaseReserved(VariantId variantId, Quantity quantity, Instant updatedAt) {
        return stockItems.releaseReserved(variantId.value(), quantity.value(), updatedAt) == 1;
    }

    @Override
    public boolean consumeReserved(VariantId variantId, Quantity quantity, Instant updatedAt) {
        return stockItems.consumeReserved(variantId.value(), quantity.value(), updatedAt) == 1;
    }

    @Override
    public boolean addOnHand(VariantId variantId, Quantity quantity, Quantity safetyStock, Instant updatedAt) {
        return stockItems.addOnHand(variantId.value(), quantity.value(), safetyStock.value(), updatedAt) == 1;
    }

    @Override
    public Optional<StockReservation> findByIdempotencyKey(String idempotencyKey) {
        return reservations.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    @Override
    public Optional<StockReservation> findById(ReservationId id) {
        return reservations.findById(id.value()).map(this::toDomain);
    }

    @Override
    public List<StockReservation> findActiveExpiredBefore(Instant now, int limit) {
        return reservations.findActiveExpiredBefore(now, limit).stream().map(this::toDomain).toList();
    }

    @Override
    public boolean transition(ReservationId id, Set<ReservationStatus> from, ReservationStatus to, Instant at) {
        List<String> fromNames = from.stream().map(Enum::name).toList();
        return reservations.transition(id.value(), fromNames, to.name(), at) == 1;
    }

    @Override
    public void save(StockReservation reservation) {
        reservations.save(new StockReservationEntity(
                reservation.id().value(),
                reservation.stockItemId().value(),
                reservation.variantId().value(),
                reservation.quantity().value(),
                reservation.status(),
                reservation.idempotencyKey(),
                reservation.reservedAt(),
                reservation.expiresAt()
        ));
    }

    @Override
    public void save(InventoryMovement movement) {
        movements.save(new StockMovementEntity(
                movement.id().value(),
                movement.stockItemId().value(),
                movement.variantId().value(),
                movement.type(),
                movement.quantity().value(),
                movement.reservationId() == null ? null : movement.reservationId().value(),
                movement.reason(),
                movement.occurredAt()
        ));
    }

    private InventoryItem toDomain(StockItemEntity entity) {
        return InventoryItem.restore(
                new InventoryItemId(entity.getId()),
                new VariantId(entity.getVariantId()),
                Quantity.of(entity.getOnHandQuantity()),
                Quantity.of(entity.getReservedQuantity()),
                Quantity.of(entity.getSafetyStockQuantity())
        );
    }

    private StockReservation toDomain(StockReservationEntity entity) {
        return new StockReservation(
                new ReservationId(entity.getId()),
                new InventoryItemId(entity.getStockItemId()),
                new VariantId(entity.getVariantId()),
                Quantity.of(entity.getQuantity()),
                entity.getStatus(),
                entity.getIdempotencyKey(),
                entity.getReservedAt(),
                entity.getExpiresAt()
        );
    }
}
