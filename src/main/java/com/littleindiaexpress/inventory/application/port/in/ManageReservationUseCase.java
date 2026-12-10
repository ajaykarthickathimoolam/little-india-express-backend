package com.littleindiaexpress.inventory.application.port.in;

import java.util.UUID;

public interface ManageReservationUseCase {

    /**
     * Reserves stock for a placed order and commits it so the expiry job leaves it alone.
     * Fails with INSUFFICIENT_STOCK when the shelf cannot cover the quantity. Returns the reservation id.
     */
    UUID holdForOrder(UUID variantId, int quantity, String idempotencyKey);

    /** Returns held stock to the shelf. Releasing an already released or consumed reservation is a no-op. */
    void release(UUID reservationId, String reason);

    /**
     * Removes held stock from the shelf after a successful delivery.
     * Consuming an already consumed reservation is a no-op.
     */
    void consume(UUID reservationId, String reason);
}
