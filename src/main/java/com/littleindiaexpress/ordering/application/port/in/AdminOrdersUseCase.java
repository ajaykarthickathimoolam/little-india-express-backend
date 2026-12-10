package com.littleindiaexpress.ordering.application.port.in;

import com.littleindiaexpress.ordering.application.dto.OrderResponse;
import com.littleindiaexpress.ordering.application.dto.OrderSummaryResponse;

import java.util.List;
import java.util.UUID;

public interface AdminOrdersUseCase {

    /** Newest first. {@code status} may be null for every status. */
    List<OrderSummaryResponse> recentOrders(String status, int limit);

    OrderResponse order(UUID orderId);

    OrderResponse confirm(UUID orderId, UUID staffUserId);

    OrderResponse cancel(UUID orderId, UUID staffUserId, String reason);
}
