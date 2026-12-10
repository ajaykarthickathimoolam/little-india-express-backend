package com.littleindiaexpress.ordering.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface FindOrderUseCase {

    Optional<OrderSnapshot> findOrder(UUID orderId);
}
