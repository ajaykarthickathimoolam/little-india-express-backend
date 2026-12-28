package com.littleindiaexpress.payment.api.controller;

import com.littleindiaexpress.payment.application.port.in.PaymentResponse;
import com.littleindiaexpress.payment.application.port.in.GetPaymentUseCase;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final GetPaymentUseCase payments;

    public PaymentController(GetPaymentUseCase payments) {
        this.payments = payments;
    }

    @GetMapping("/orders/{orderId}")
    public PaymentResponse byOrder(@PathVariable UUID orderId) {
        return payments.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment for order " + orderId));
    }
}
