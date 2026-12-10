package com.littleindiaexpress.inventory.application.command;

import java.util.UUID;

public record ReserveStockCommand(UUID variantId, int quantity, String idempotencyKey) {
}
