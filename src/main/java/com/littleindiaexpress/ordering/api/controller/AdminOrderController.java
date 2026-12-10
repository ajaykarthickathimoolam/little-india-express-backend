package com.littleindiaexpress.ordering.api.controller;

import com.littleindiaexpress.ordering.api.request.CancelOrderRequest;
import com.littleindiaexpress.ordering.application.dto.OrderResponse;
import com.littleindiaexpress.ordering.application.dto.OrderSummaryResponse;
import com.littleindiaexpress.ordering.application.port.in.AdminOrdersUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {

    private static final int MAX_LIMIT = 200;

    private final AdminOrdersUseCase adminOrders;

    public AdminOrderController(AdminOrdersUseCase adminOrders) {
        this.adminOrders = adminOrders;
    }

    @GetMapping
    public List<OrderSummaryResponse> recent(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return adminOrders.recentOrders(status, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/{orderId}")
    public OrderResponse one(@PathVariable UUID orderId) {
        return adminOrders.order(orderId);
    }

    @PostMapping("/{orderId}/confirm")
    public OrderResponse confirm(@PathVariable UUID orderId) {
        return adminOrders.confirm(orderId, CurrentUser.id());
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(
            @PathVariable UUID orderId,
            @Valid @RequestBody(required = false) CancelOrderRequest request
    ) {
        return adminOrders.cancel(orderId, CurrentUser.id(), request == null ? null : request.reason());
    }
}
