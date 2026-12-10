package com.littleindiaexpress.delivery.application.port.in;

import com.littleindiaexpress.delivery.application.dto.TrackingResponse;

import java.util.UUID;

public interface TrackOrderUseCase {

    TrackingResponse track(UUID userId, UUID orderId);
}
