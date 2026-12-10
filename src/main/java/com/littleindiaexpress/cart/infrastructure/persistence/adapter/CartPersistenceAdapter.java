package com.littleindiaexpress.cart.infrastructure.persistence.adapter;

import com.littleindiaexpress.cart.application.port.out.CartRepository;
import com.littleindiaexpress.cart.domain.model.Cart;
import com.littleindiaexpress.cart.domain.model.CartItem;
import com.littleindiaexpress.cart.infrastructure.persistence.entity.CartEntity;
import com.littleindiaexpress.cart.infrastructure.persistence.entity.CartItemEntity;
import com.littleindiaexpress.cart.infrastructure.persistence.repository.CartItemJpaRepository;
import com.littleindiaexpress.cart.infrastructure.persistence.repository.CartJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class CartPersistenceAdapter implements CartRepository {

    private final CartJpaRepository carts;
    private final CartItemJpaRepository items;

    public CartPersistenceAdapter(CartJpaRepository carts, CartItemJpaRepository items) {
        this.carts = carts;
        this.items = items;
    }

    @Override
    public Optional<Cart> findByUserId(UUID userId) {
        return carts.findByUserId(userId).map(entity -> Cart.restore(
                entity.getId(),
                entity.getUserId(),
                entity.getVersion(),
                items.findByCartIdOrderByAddedAtAscIdAsc(entity.getId()).stream()
                        .map(item -> new CartItem(item.getId(), item.getVariantId(), item.getQuantity(), item.getAddedAt()))
                        .toList(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        ));
    }

    @Override
    public void save(Cart cart) {
        carts.save(new CartEntity(cart.id(), cart.userId(), cart.version(), cart.createdAt(), cart.updatedAt()));
        items.deleteByCartId(cart.id());
        items.saveAll(cart.items().stream()
                .map(item -> new CartItemEntity(item.id(), cart.id(), item.variantId(), item.quantity(), item.addedAt()))
                .toList());
    }
}
