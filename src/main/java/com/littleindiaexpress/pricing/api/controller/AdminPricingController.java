package com.littleindiaexpress.pricing.api.controller;

import com.littleindiaexpress.pricing.api.request.SetPriceRequest;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.pricing.application.port.in.SetPriceUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/pricing")
public class AdminPricingController {

    private final SetPriceUseCase setPrice;

    public AdminPricingController(SetPriceUseCase setPrice) {
        this.setPrice = setPrice;
    }

    @PutMapping("/variants/{variantId}/price")
    public PriceResponse setPrice(@PathVariable UUID variantId, @Valid @RequestBody SetPriceRequest request) {
        return setPrice.setPrice(variantId, request.amountMinor(), request.compareAtMinor());
    }
}
