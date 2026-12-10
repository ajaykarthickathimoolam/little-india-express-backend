package com.littleindiaexpress.ordering.application.port.in;

import com.littleindiaexpress.ordering.application.dto.OrderResponse;
import com.littleindiaexpress.ordering.application.dto.OrderSummaryResponse;

import java.util.List;
import java.util.UUID;

public interface CustomerOrdersUseCase {

    List<OrderSummaryResponse> myOrders(UUID userId);

    OrderResponse myOrder(UUID userId, UUID orderId);

    OrderResponse cancelMine(UUID userId, UUID orderId);
}
