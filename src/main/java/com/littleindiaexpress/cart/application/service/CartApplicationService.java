package com.littleindiaexpress.cart.application.service;

import com.littleindiaexpress.cart.application.dto.CartItemResponse;
import com.littleindiaexpress.cart.application.dto.CartResponse;
import com.littleindiaexpress.cart.application.port.in.CartContentsUseCase;
import com.littleindiaexpress.cart.application.port.in.CartLine;
import com.littleindiaexpress.cart.application.port.in.ManageCartUseCase;
import com.littleindiaexpress.cart.application.port.out.CartRepository;
import com.littleindiaexpress.cart.domain.exception.InvalidCartException;
import com.littleindiaexpress.cart.domain.model.Cart;
import com.littleindiaexpress.cart.domain.model.CartItem;
import com.littleindiaexpress.catalogue.application.port.in.FindVariantUseCase;
import com.littleindiaexpress.catalogue.application.port.in.VariantSummary;
import com.littleindiaexpress.inventory.application.port.in.StockLevelsUseCase;
import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartApplicationService implements ManageCartUseCase, CartContentsUseCase {

    private final CartRepository carts;
    private final FindVariantUseCase variants;
    private final GetCurrentPricesUseCase prices;
    private final StockLevelsUseCase stockLevels;
    private final Clock clock;

    public CartApplicationService(
            CartRepository carts,
            FindVariantUseCase variants,
            GetCurrentPricesUseCase prices,
            StockLevelsUseCase stockLevels,
            Clock clock
    ) {
        this.carts = carts;
        this.variants = variants;
        this.prices = prices;
        this.stockLevels = stockLevels;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CartResponse view(UUID userId) {
        return carts.findByUserId(userId).map(this::toResponse).orElseGet(this::emptyCart);
    }

    @Override
    @Transactional
    public CartResponse addItem(UUID userId, UUID variantId, int quantity) {
        VariantSummary variant = variants.findVariant(variantId)
                .orElseThrow(() -> new InvalidCartException("This product is not in the catalogue"));
        if (!variant.isPublished()) {
            throw new InvalidCartException(variant.productName() + " is not on sale");
        }
        Cart cart = carts.findByUserId(userId).orElseGet(() -> Cart.open(UUID.randomUUID(), userId, clock.instant()));
        cart.add(variantId, quantity, clock.instant());
        carts.save(cart);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse changeQuantity(UUID userId, UUID variantId, int quantity) {
        Cart cart = carts.findByUserId(userId)
                .orElseThrow(() -> new InvalidCartException("This item is not in the cart"));
        cart.changeQuantity(variantId, quantity, clock.instant());
        carts.save(cart);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(UUID userId, UUID variantId) {
        return carts.findByUserId(userId)
                .map(cart -> {
                    cart.remove(variantId, clock.instant());
                    carts.save(cart);
                    return toResponse(cart);
                })
                .orElseGet(this::emptyCart);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CartLine> contents(UUID userId) {
        return carts.findByUserId(userId)
                .map(cart -> cart.items().stream().map(item -> new CartLine(item.variantId(), item.quantity())).toList())
                .orElse(List.of());
    }

    @Override
    @Transactional
    public void clear(UUID userId) {
        carts.findByUserId(userId).ifPresent(cart -> {
            cart.clear(clock.instant());
            carts.save(cart);
        });
    }

    private CartResponse toResponse(Cart cart) {
        if (cart.items().isEmpty()) {
            return emptyCart();
        }
        List<UUID> variantIds = cart.items().stream().map(CartItem::variantId).toList();
        Map<UUID, VariantSummary> summaries = variants.findVariants(variantIds).stream()
                .collect(Collectors.toMap(VariantSummary::variantId, Function.identity()));
        Map<UUID, PriceResponse> current = prices.currentPrices(variantIds).stream()
                .collect(Collectors.toMap(PriceResponse::variantId, Function.identity()));
        Map<UUID, Integer> available = stockLevels.availableQuantities(variantIds);

        List<CartItemResponse> items = cart.items().stream()
                .map(item -> toItem(item, summaries.get(item.variantId()), current.get(item.variantId()),
                        available.get(item.variantId())))
                .toList();
        long subtotal = items.stream()
                .filter(item -> item.lineTotalMinor() != null)
                .mapToLong(CartItemResponse::lineTotalMinor)
                .sum();
        int count = items.stream().mapToInt(CartItemResponse::quantity).sum();
        boolean ready = items.stream().allMatch(item -> item.issue() == null);
        return new CartResponse(items, count, subtotal, Money.USD, ready);
    }

    private CartItemResponse toItem(CartItem item, VariantSummary variant, PriceResponse price, Integer available) {
        String issue = null;
        if (variant == null || !variant.isPublished()) {
            issue = "UNAVAILABLE";
        } else if (price == null) {
            issue = "NO_PRICE";
        } else if (available == null || available == 0) {
            issue = "OUT_OF_STOCK";
        } else if (available < item.quantity()) {
            issue = "NOT_ENOUGH_STOCK";
        }
        Long unitPrice = price == null ? null : price.amountMinor();
        Long compareAt = price == null ? null : price.compareAtMinor();
        return new CartItemResponse(
                item.variantId(),
                variant == null ? null : variant.productId(),
                variant == null ? "Item no longer listed" : variant.productName(),
                variant == null ? null : variant.label(),
                variant == null ? null : variant.sku(),
                variant == null ? null : variant.imageUrl(),
                item.quantity(),
                unitPrice,
                compareAt,
                unitPrice == null ? null : unitPrice * item.quantity(),
                available,
                issue
        );
    }

    private CartResponse emptyCart() {
        return new CartResponse(List.of(), 0, 0, Money.USD, false);
    }
}
