package com.littleindiaexpress.inventory.domain.model;

import com.littleindiaexpress.inventory.domain.event.StockReserved;

public record ReservationDraft(
        StockReservation reservation,
        InventoryMovement movement,
        StockReserved event
) {
}
