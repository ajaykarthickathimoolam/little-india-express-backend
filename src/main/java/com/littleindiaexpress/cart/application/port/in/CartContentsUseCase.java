package com.littleindiaexpress.cart.application.port.in;

import java.util.List;
import java.util.UUID;

public interface CartContentsUseCase {

    /** Lines in the order they were added. An empty list when the user has no cart. */
    List<CartLine> contents(UUID userId);

    void clear(UUID userId);
}
