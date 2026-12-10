package com.littleindiaexpress.cart.api.controller;

import com.littleindiaexpress.cart.api.request.AddCartItemRequest;
import com.littleindiaexpress.cart.api.request.ChangeQuantityRequest;
import com.littleindiaexpress.cart.application.dto.CartResponse;
import com.littleindiaexpress.cart.application.port.in.ManageCartUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final ManageCartUseCase cart;

    public CartController(ManageCartUseCase cart) {
        this.cart = cart;
    }

    @GetMapping
    public CartResponse view() {
        return cart.view(CurrentUser.id());
    }

    @PostMapping("/items")
    public CartResponse add(@Valid @RequestBody AddCartItemRequest request) {
        return cart.addItem(CurrentUser.id(), request.variantId(), request.quantity());
    }

    @PutMapping("/items/{variantId}")
    public CartResponse changeQuantity(@PathVariable UUID variantId, @Valid @RequestBody ChangeQuantityRequest request) {
        return cart.changeQuantity(CurrentUser.id(), variantId, request.quantity());
    }

    @DeleteMapping("/items/{variantId}")
    public CartResponse remove(@PathVariable UUID variantId) {
        return cart.removeItem(CurrentUser.id(), variantId);
    }
}
