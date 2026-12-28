package com.littleindiaexpress.payment.api.controller;

import com.littleindiaexpress.payment.application.port.in.PaymentResponse;
import com.littleindiaexpress.payment.application.port.in.GetPaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.ManageCodUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/payments")
public class AdminPaymentController {

    private static final int MAX_LIMIT = 200;

    private final ManageCodUseCase manage;
    private final GetPaymentUseCase payments;

    public AdminPaymentController(ManageCodUseCase manage, GetPaymentUseCase payments) {
        this.manage = manage;
        this.payments = payments;
    }

    @GetMapping
    public List<PaymentResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return manage.list(status, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse get(@PathVariable UUID paymentId) {
        return payments.get(paymentId);
    }
}
