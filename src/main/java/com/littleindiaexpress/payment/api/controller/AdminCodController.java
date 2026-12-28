package com.littleindiaexpress.payment.api.controller;

import com.littleindiaexpress.payment.api.request.HandOverCashRequest;
import com.littleindiaexpress.payment.api.request.ReconcileCodRequest;
import com.littleindiaexpress.payment.application.port.in.PaymentResponse;
import com.littleindiaexpress.payment.application.port.in.ManageCodUseCase;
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
@RequestMapping("/api/v1/admin/cod")
public class AdminCodController {

    private static final int MAX_LIMIT = 200;

    private final ManageCodUseCase cod;

    public AdminCodController(ManageCodUseCase cod) {
        this.cod = cod;
    }

    @GetMapping
    public List<PaymentResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return cod.list(status, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @PostMapping("/{paymentId}/handover")
    public PaymentResponse handOver(
            @PathVariable UUID paymentId,
            @Valid @RequestBody HandOverCashRequest request
    ) {
        return cod.handOver(paymentId, CurrentUser.id(), request.receivedBy());
    }

    @PostMapping("/{paymentId}/reconcile")
    public PaymentResponse reconcile(
            @PathVariable UUID paymentId,
            @Valid @RequestBody ReconcileCodRequest request
    ) {
        return cod.reconcile(paymentId, CurrentUser.id(), request.actualMinor(), request.note());
    }
}
