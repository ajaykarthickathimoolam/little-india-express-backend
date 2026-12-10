package com.littleindiaexpress.pricing.api.controller;

import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController {

    private static final int MAX_VARIANTS = 200;

    private final GetCurrentPricesUseCase prices;

    public PricingController(GetCurrentPricesUseCase prices) {
        this.prices = prices;
    }

    @GetMapping("/prices")
    public List<PriceResponse> prices(@RequestParam(name = "variantIds", defaultValue = "") List<UUID> variantIds) {
        if (variantIds.size() > MAX_VARIANTS) {
            throw new BusinessException("TOO_MANY_VARIANTS", "Ask for at most " + MAX_VARIANTS + " variants at once");
        }
        return prices.currentPrices(variantIds);
    }
}
