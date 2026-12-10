package com.littleindiaexpress.fulfilment.api.controller;

import com.littleindiaexpress.fulfilment.application.dto.FulfilmentResponse;
import com.littleindiaexpress.fulfilment.application.dto.FulfilmentSummaryResponse;
import com.littleindiaexpress.fulfilment.application.port.in.ManageFulfilmentUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/fulfilments")
public class AdminFulfilmentController {

    private static final int MAX_LIMIT = 200;

    private final ManageFulfilmentUseCase fulfilments;

    public AdminFulfilmentController(ManageFulfilmentUseCase fulfilments) {
        this.fulfilments = fulfilments;
    }

    @PostMapping("/orders/{orderId}/start")
    @ResponseStatus(HttpStatus.CREATED)
    public FulfilmentResponse start(@PathVariable UUID orderId) {
        return fulfilments.start(orderId);
    }

    @GetMapping
    public List<FulfilmentSummaryResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return fulfilments.list(status, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/{fulfilmentId}")
    public FulfilmentResponse get(@PathVariable UUID fulfilmentId) {
        return fulfilments.get(fulfilmentId);
    }

    @PostMapping("/{fulfilmentId}/lines/{variantId}/pick")
    public FulfilmentResponse pickLine(@PathVariable UUID fulfilmentId, @PathVariable UUID variantId) {
        return fulfilments.pickLine(fulfilmentId, variantId);
    }

    @PostMapping("/{fulfilmentId}/pick-all")
    public FulfilmentResponse pickAll(@PathVariable UUID fulfilmentId) {
        return fulfilments.pickAll(fulfilmentId);
    }

    @PostMapping("/{fulfilmentId}/pack")
    public FulfilmentResponse pack(@PathVariable UUID fulfilmentId) {
        return fulfilments.pack(fulfilmentId);
    }

    @PostMapping("/{fulfilmentId}/ready")
    public FulfilmentResponse ready(@PathVariable UUID fulfilmentId) {
        return fulfilments.readyForDispatch(fulfilmentId);
    }

    @PostMapping("/{fulfilmentId}/cancel")
    public FulfilmentResponse cancel(@PathVariable UUID fulfilmentId) {
        return fulfilments.cancel(fulfilmentId);
    }
}
