package com.littleindiaexpress.cart.application.port.out;

import com.littleindiaexpress.cart.domain.model.Cart;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository {

    Optional<Cart> findByUserId(UUID userId);

    void save(Cart cart);
}
