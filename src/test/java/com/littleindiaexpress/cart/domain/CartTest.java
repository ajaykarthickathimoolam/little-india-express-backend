package com.littleindiaexpress.cart.domain;

import com.littleindiaexpress.cart.domain.exception.InvalidCartException;
import com.littleindiaexpress.cart.domain.model.Cart;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CartTest {

    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");
    private static final UUID VARIANT_A = UUID.randomUUID();
    private static final UUID VARIANT_B = UUID.randomUUID();

    @Test
    void addingTheSameVariantIncreasesItsQuantity() {
        Cart cart = Cart.open(UUID.randomUUID(), UUID.randomUUID(), NOW);
        cart.add(VARIANT_A, 2, NOW);
        cart.add(VARIANT_A, 3, NOW);

        assertThat(cart.items()).hasSize(1);
        assertThat(cart.items().get(0).quantity()).isEqualTo(5);
    }

    @Test
    void zeroQuantityRemovesTheLine() {
        Cart cart = Cart.open(UUID.randomUUID(), UUID.randomUUID(), NOW);
        cart.add(VARIANT_A, 1, NOW);
        cart.add(VARIANT_B, 1, NOW);
        cart.changeQuantity(VARIANT_A, 0, NOW);

        assertThat(cart.items()).extracting(item -> item.variantId()).containsExactly(VARIANT_B);
    }

    @Test
    void rejectsMoreThanFiftyOfOneItem() {
        Cart cart = Cart.open(UUID.randomUUID(), UUID.randomUUID(), NOW);
        cart.add(VARIANT_A, 50, NOW);

        assertThatThrownBy(() -> cart.add(VARIANT_A, 1, NOW))
                .isInstanceOf(InvalidCartException.class)
                .hasMessageContaining("50");
    }
}
