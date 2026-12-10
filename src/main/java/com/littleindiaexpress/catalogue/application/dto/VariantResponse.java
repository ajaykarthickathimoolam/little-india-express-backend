package com.littleindiaexpress.catalogue.application.dto;

import java.util.UUID;

public record VariantResponse(UUID variantId, String sku, String label) {
}
