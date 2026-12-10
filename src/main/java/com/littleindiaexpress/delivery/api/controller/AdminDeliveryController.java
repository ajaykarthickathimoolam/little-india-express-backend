package com.littleindiaexpress.delivery.api.controller;

import com.littleindiaexpress.delivery.api.request.AssignDriverRequest;
import com.littleindiaexpress.delivery.api.request.CompleteDeliveryRequest;
import com.littleindiaexpress.delivery.api.request.FailDeliveryRequest;
import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.dto.DeliverySummaryResponse;
import com.littleindiaexpress.delivery.application.port.in.ManageDeliveryUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/deliveries")
public class AdminDeliveryController {

    private static final int MAX_LIMIT = 200;

    private final ManageDeliveryUseCase deliveries;

    public AdminDeliveryController(ManageDeliveryUseCase deliveries) {
        this.deliveries = deliveries;
    }

    @PostMapping("/fulfilments/{fulfilmentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse create(@PathVariable UUID fulfilmentId) {
        return deliveries.createFromFulfilment(fulfilmentId);
    }

    @GetMapping
    public List<DeliverySummaryResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return deliveries.list(status, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/{deliveryId}")
    public DeliveryResponse get(@PathVariable UUID deliveryId) {
        return deliveries.get(deliveryId);
    }

    @PostMapping("/{deliveryId}/assign")
    public DeliveryResponse assign(@PathVariable UUID deliveryId, @Valid @RequestBody AssignDriverRequest request) {
        return deliveries.assign(deliveryId, request.driverName());
    }

    @PostMapping("/{deliveryId}/dispatch")
    public DeliveryResponse dispatch(@PathVariable UUID deliveryId) {
        return deliveries.dispatch(deliveryId);
    }

    @PostMapping("/{deliveryId}/complete")
    public DeliveryResponse complete(
            @PathVariable UUID deliveryId,
            @RequestBody(required = false) CompleteDeliveryRequest request
    ) {
        return deliveries.complete(deliveryId, request == null ? null : request.otp());
    }

    @PostMapping("/{deliveryId}/otp/resend")
    public DeliveryResponse resendOtp(@PathVariable UUID deliveryId) {
        return deliveries.resendCodOtp(deliveryId);
    }

    @PostMapping("/{deliveryId}/fail")
    public DeliveryResponse fail(
            @PathVariable UUID deliveryId,
            @Valid @RequestBody(required = false) FailDeliveryRequest request
    ) {
        return deliveries.fail(deliveryId, request == null ? null : request.reason());
    }
}
