package com.littleindiaexpress.payment.api.controller;

import com.littleindiaexpress.payment.application.port.in.CodEligibilityResponse;
import com.littleindiaexpress.payment.application.port.in.CheckCodEligibilityUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class CodEligibilityController {

    private final CheckCodEligibilityUseCase eligibility;

    public CodEligibilityController(CheckCodEligibilityUseCase eligibility) {
        this.eligibility = eligibility;
    }

    @GetMapping("/cod-eligibility")
    public CodEligibilityResponse check(
            @RequestParam long amountMinor,
            @RequestParam String region
    ) {
        return eligibility.check(amountMinor, region);
    }
}
