package com.littleindiaexpress.cart.application.port.in;

import java.util.UUID;

public record CartLine(UUID variantId, int quantity) {
}
