package com.littleindiaexpress.catalogue.domain;

import com.littleindiaexpress.catalogue.domain.event.ProductPublished;
import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import com.littleindiaexpress.catalogue.domain.exception.ProductNotPublishableException;
import com.littleindiaexpress.catalogue.domain.model.Product;
import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.domain.model.ProductVariant;
import com.littleindiaexpress.catalogue.domain.model.Sku;
import com.littleindiaexpress.catalogue.domain.model.Slug;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    @Test
    void cannotPublishWithoutAPackSize() {
        Product product = basmati();

        assertThatThrownBy(() -> product.publish(NOW))
                .isInstanceOf(ProductNotPublishableException.class);
        assertThat(product.status()).isEqualTo(ProductStatus.DRAFT);
    }

    @Test
    void publishingAProductWithAVariantRaisesProductPublished() {
        Product product = basmati();
        ProductVariant variant = product.addVariant(UUID.randomUUID(), Sku.of("rice-bas-5kg"), "5 kg", NOW);

        ProductPublished event = product.publish(NOW);

        assertThat(product.status()).isEqualTo(ProductStatus.PUBLISHED);
        assertThat(event.variantIds()).containsExactly(variant.id());
        assertThat(event.slug()).isEqualTo("royal-basmati-rice");
    }

    @Test
    void rejectsTheSameSkuTwiceOnOneProduct() {
        Product product = basmati();
        product.addVariant(UUID.randomUUID(), Sku.of("RICE-BAS-5KG"), "5 kg", NOW);

        assertThatThrownBy(() -> product.addVariant(UUID.randomUUID(), Sku.of("rice-bas-5kg"), "5 kg bag", NOW))
                .isInstanceOf(InvalidCatalogueStateException.class);
    }

    @Test
    void archivedProductCannotBePublished() {
        Product product = basmati();
        product.addVariant(UUID.randomUUID(), Sku.of("RICE-BAS-1KG"), "1 kg", NOW);
        product.archive(NOW);

        assertThatThrownBy(() -> product.publish(NOW))
                .isInstanceOf(ProductNotPublishableException.class);
    }

    @Test
    void skuAndSlugAreNormalized() {
        assertThat(Sku.of("  atta-10kg ").value()).isEqualTo("ATTA-10KG");
        assertThat(Slug.from("Chakki Atta (Whole Wheat)").value()).isEqualTo("chakki-atta-whole-wheat");
        assertThatThrownBy(() -> Sku.of("a b")).isInstanceOf(InvalidCatalogueStateException.class);
        assertThatThrownBy(() -> Slug.from("!!!")).isInstanceOf(InvalidCatalogueStateException.class);
    }

    private static Product basmati() {
        return Product.draft(UUID.randomUUID(), UUID.randomUUID(), "Royal Basmati Rice", "Aged long grain", null, NOW);
    }
}
