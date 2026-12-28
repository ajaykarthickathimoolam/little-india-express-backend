package com.littleindiaexpress.pricing.api.controller;

import com.littleindiaexpress.pricing.application.dto.OfferCampaignResponse;
import com.littleindiaexpress.pricing.application.service.OfferApplicationService;
import com.littleindiaexpress.pricing.domain.model.OfferBanner;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/offers")
public class OfferController {

    private final OfferApplicationService offers;

    public OfferController(OfferApplicationService offers) {
        this.offers = offers;
    }

    @GetMapping("/active")
    public List<OfferCampaignResponse> active() {
        return offers.active();
    }

    @GetMapping("/banners/{bannerId}")
    public ResponseEntity<byte[]> banner(@PathVariable UUID bannerId) {
        OfferBanner banner = offers.banner(bannerId);
        // Each upload gets a new id, so a banner never changes once served.
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(banner.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(banner.image());
    }
}
