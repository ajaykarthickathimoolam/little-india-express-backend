package com.littleindiaexpress.ordering.api.controller;

import com.littleindiaexpress.ordering.api.request.PlaceOrderRequest;
import com.littleindiaexpress.ordering.application.command.PlaceOrderCommand;
import com.littleindiaexpress.ordering.application.dto.OrderResponse;
import com.littleindiaexpress.ordering.application.dto.OrderSummaryResponse;
import com.littleindiaexpress.ordering.application.port.in.CustomerOrdersUseCase;
import com.littleindiaexpress.ordering.application.port.in.PlaceOrderUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final PlaceOrderUseCase placeOrder;
    private final CustomerOrdersUseCase customerOrders;

    public OrderController(PlaceOrderUseCase placeOrder, CustomerOrdersUseCase customerOrders) {
        this.placeOrder = placeOrder;
        this.customerOrders = customerOrders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody PlaceOrderRequest request) {
        return placeOrder.place(new PlaceOrderCommand(
                CurrentUser.id(),
                request.addressId(),
                request.idempotencyKey(),
                request.paymentMethod()
        ));
    }

    @GetMapping
    public List<OrderSummaryResponse> mine() {
        return customerOrders.myOrders(CurrentUser.id());
    }

    @GetMapping("/{orderId}")
    public OrderResponse one(@PathVariable UUID orderId) {
        return customerOrders.myOrder(CurrentUser.id(), orderId);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable UUID orderId) {
        return customerOrders.cancelMine(CurrentUser.id(), orderId);
    }
}
