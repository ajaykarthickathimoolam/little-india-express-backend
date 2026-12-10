package com.littleindiaexpress.inventory.domain;

import com.littleindiaexpress.inventory.domain.exception.InsufficientStockException;
import com.littleindiaexpress.inventory.domain.exception.InvalidInventoryStateException;
import com.littleindiaexpress.inventory.domain.model.InventoryItem;
import com.littleindiaexpress.inventory.domain.model.InventoryItemId;
import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.ReservationDraft;
import com.littleindiaexpress.inventory.domain.model.VariantId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InventoryItemTest {

    @Test
    void availableQuantitySubtractsReservedAndSafetyStock() {
        InventoryItem item = item(10, 3, 2);

        assertThat(item.available()).isEqualTo(Quantity.of(5));
    }

    @Test
    void planReservationRejectsMoreThanAvailable() {
        InventoryItem item = item(10, 0, 2);

        assertThatThrownBy(() -> item.planReservation(Quantity.of(9), "key", Instant.now(), Instant.now().plusSeconds(60)))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(item.available()).isEqualTo(Quantity.of(8));
    }

    @Test
    void planReservationBuildsReservationMovementAndEvent() {
        InventoryItem item = item(4, 0, 0);
        Instant now = Instant.parse("2026-12-09T10:00:00Z");

        ReservationDraft draft = item.planReservation(Quantity.of(1), "checkout-1", now, now.plusSeconds(60));

        assertThat(draft.reservation().quantity()).isEqualTo(Quantity.of(1));
        assertThat(draft.reservation().idempotencyKey()).isEqualTo("checkout-1");
        assertThat(draft.movement().reservationId()).isEqualTo(draft.reservation().id());
        assertThat(draft.event().eventType()).isEqualTo("StockReserved");
        assertThat(draft.event().quantity()).isEqualTo(1);
        assertThat(item.reserved()).isEqualTo(Quantity.zero());
    }

    @Test
    void receiptBelowSafetyStockIsRejected() {
        assertThatThrownBy(() -> InventoryItem.receive(
                new InventoryItemId(UUID.randomUUID()),
                new VariantId(UUID.randomUUID()),
                Quantity.of(1),
                Quantity.of(2)
        )).isInstanceOf(InvalidInventoryStateException.class);
    }

    private InventoryItem item(int onHand, int reserved, int safetyStock) {
        return InventoryItem.restore(
                new InventoryItemId(UUID.randomUUID()),
                new VariantId(UUID.randomUUID()),
                Quantity.of(onHand),
                Quantity.of(reserved),
                Quantity.of(safetyStock)
        );
    }
}
