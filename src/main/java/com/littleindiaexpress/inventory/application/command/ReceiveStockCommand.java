package com.littleindiaexpress.inventory.application.command;

import java.util.UUID;

public record ReceiveStockCommand(UUID variantId, int onHandQuantity, int safetyStockQuantity) {
}
