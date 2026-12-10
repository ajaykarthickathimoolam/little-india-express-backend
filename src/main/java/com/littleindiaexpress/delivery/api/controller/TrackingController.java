package com.littleindiaexpress.delivery.api.controller;

import com.littleindiaexpress.delivery.application.dto.TrackingResponse;
import com.littleindiaexpress.delivery.application.port.in.TrackOrderUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tracking")
public class TrackingController {

    private final TrackOrderUseCase tracking;

    public TrackingController(TrackOrderUseCase tracking) {
        this.tracking = tracking;
    }

    @GetMapping("/orders/{orderId}")
    public TrackingResponse track(@PathVariable UUID orderId) {
        return tracking.track(CurrentUser.id(), orderId);
    }
}
