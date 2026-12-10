package com.littleindiaexpress.inventory.application.port.out;

import com.littleindiaexpress.inventory.domain.model.InventoryItem;
import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.VariantId;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository {

    Optional<InventoryItem> findByVariantId(VariantId variantId);

    List<InventoryItem> findByVariantIds(Collection<UUID> variantIds);

    void save(InventoryItem item, Instant occurredAt);

    boolean reserveIfAvailable(VariantId variantId, Quantity quantity, Instant updatedAt);

    boolean releaseReserved(VariantId variantId, Quantity quantity, Instant updatedAt);

    /** Reduces on-hand and reserved together when a committed hold is fulfilled. */
    boolean consumeReserved(VariantId variantId, Quantity quantity, Instant updatedAt);

    /** Adds received units and optionally replaces safety stock. */
    boolean addOnHand(VariantId variantId, Quantity quantity, Quantity safetyStock, Instant updatedAt);
}
