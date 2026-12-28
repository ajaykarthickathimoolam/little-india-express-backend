package com.littleindiaexpress.pricing.api.controller;

import com.littleindiaexpress.pricing.api.request.SetPriceRequest;
import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.pricing.application.port.in.SetPriceUseCase;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/pricing")
public class AdminPricingController {

    private static final int MAX_VARIANTS = 200;

    private final SetPriceUseCase setPrice;
    private final GetCurrentPricesUseCase prices;

    public AdminPricingController(SetPriceUseCase setPrice, GetCurrentPricesUseCase prices) {
        this.setPrice = setPrice;
        this.prices = prices;
    }

    @GetMapping("/prices")
    public List<PriceResponse> basePrices(@RequestParam(name = "variantIds", defaultValue = "") List<UUID> variantIds) {
        if (variantIds.size() > MAX_VARIANTS) {
            throw new BusinessException("TOO_MANY_VARIANTS", "Ask for at most " + MAX_VARIANTS + " variants at once");
        }
        return prices.basePrices(variantIds);
    }

    @PutMapping("/variants/{variantId}/price")
    public PriceResponse setPrice(@PathVariable UUID variantId, @Valid @RequestBody SetPriceRequest request) {
        return setPrice.setPrice(variantId, request.amountMinor(), request.compareAtMinor());
    }
}
