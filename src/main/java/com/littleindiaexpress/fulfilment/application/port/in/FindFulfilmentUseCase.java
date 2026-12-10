package com.littleindiaexpress.fulfilment.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface FindFulfilmentUseCase {

    Optional<FulfilmentSnapshot> findById(UUID fulfilmentId);

    Optional<FulfilmentSnapshot> findByOrderId(UUID orderId);
}
