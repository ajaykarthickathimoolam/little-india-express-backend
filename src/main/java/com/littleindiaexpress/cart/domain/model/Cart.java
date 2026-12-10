package com.littleindiaexpress.cart.domain.model;

import com.littleindiaexpress.cart.domain.exception.InvalidCartException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class Cart {

    public static final int MAX_LINE_QUANTITY = 50;
    public static final int MAX_LINES = 60;

    private final UUID id;
    private final UUID userId;
    private final Long version;
    private final Instant createdAt;
    private final List<CartItem> items;
    private Instant updatedAt;

    private Cart(UUID id, UUID userId, Long version, List<CartItem> items, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.userId = userId;
        this.version = version;
        this.items = new ArrayList<>(items);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Cart open(UUID id, UUID userId, Instant now) {
        return new Cart(id, userId, null, List.of(), now, now);
    }

    public static Cart restore(UUID id, UUID userId, Long version, List<CartItem> items, Instant createdAt, Instant updatedAt) {
        return new Cart(id, userId, version, items, createdAt, updatedAt);
    }

    public void add(UUID variantId, int quantity, Instant now) {
        requirePositive(quantity);
        Optional<CartItem> existing = find(variantId);
        if (existing.isPresent()) {
            replace(existing.get().withQuantity(withinLimit(existing.get().quantity() + quantity)));
        } else {
            if (items.size() >= MAX_LINES) {
                throw new InvalidCartException("A cart can hold at most " + MAX_LINES + " different items");
            }
            items.add(new CartItem(UUID.randomUUID(), variantId, withinLimit(quantity), now));
        }
        updatedAt = now;
    }

    /** Sets the quantity of an item already in the cart. Zero removes it. */
    public void changeQuantity(UUID variantId, int quantity, Instant now) {
        if (quantity < 0) {
            throw new InvalidCartException("Quantity cannot be negative");
        }
        CartItem item = find(variantId)
                .orElseThrow(() -> new InvalidCartException("This item is not in the cart"));
        if (quantity == 0) {
            items.remove(item);
        } else {
            replace(item.withQuantity(withinLimit(quantity)));
        }
        updatedAt = now;
    }

    public void remove(UUID variantId, Instant now) {
        if (items.removeIf(item -> item.variantId().equals(variantId))) {
            updatedAt = now;
        }
    }

    public void clear(Instant now) {
        if (!items.isEmpty()) {
            items.clear();
            updatedAt = now;
        }
    }

    private Optional<CartItem> find(UUID variantId) {
        return items.stream().filter(item -> item.variantId().equals(variantId)).findFirst();
    }

    private void replace(CartItem updated) {
        items.replaceAll(item -> item.id().equals(updated.id()) ? updated : item);
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new InvalidCartException("Quantity must be at least 1");
        }
    }

    private static int withinLimit(int quantity) {
        if (quantity > MAX_LINE_QUANTITY) {
            throw new InvalidCartException("You can add at most " + MAX_LINE_QUANTITY + " of one item");
        }
        return quantity;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public Long version() {
        return version;
    }

    public List<CartItem> items() {
        return Collections.unmodifiableList(items);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
