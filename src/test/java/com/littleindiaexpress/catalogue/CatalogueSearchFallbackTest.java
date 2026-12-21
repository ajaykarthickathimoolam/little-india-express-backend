package com.littleindiaexpress.catalogue;

import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogueSearchFallbackTest {

    @Test
    void fallbackMatchesNameSkuAndLabel() {
        ProductResponse rice = product("Sona Masoori Rice", "Everyday rice", "RICE-SONA-10LB", "10 lb");
        ProductResponse tea = product("Masala Chai", "Spiced tea", "TEA-CHAI-250G", "250 g");

        assertThat(matches(rice, "sona")).isTrue();
        assertThat(matches(rice, "rice-sona")).isTrue();
        assertThat(matches(rice, "10 lb")).isTrue();
        assertThat(matches(tea, "sona")).isFalse();
    }

    private static boolean matches(ProductResponse product, String needle) {
        String lowered = needle.toLowerCase();
        if (contains(product.name(), lowered) || contains(product.description(), lowered)) {
            return true;
        }
        return product.variants().stream().anyMatch(variant ->
                contains(variant.sku(), lowered) || contains(variant.label(), lowered));
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    private static ProductResponse product(String name, String description, String sku, String label) {
        return new ProductResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                name,
                name.toLowerCase().replace(' ', '-'),
                description,
                null,
                "PUBLISHED",
                List.of(new com.littleindiaexpress.catalogue.application.dto.VariantResponse(
                        UUID.randomUUID(), sku, label)),
                List.of()
        );
    }
}
