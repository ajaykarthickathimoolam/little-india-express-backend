package com.littleindiaexpress.pricing.api.controller;

import com.littleindiaexpress.pricing.api.request.OfferCampaignRequest;
import com.littleindiaexpress.pricing.application.dto.OfferCampaignResponse;
import com.littleindiaexpress.pricing.application.service.OfferApplicationService;
import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/offers")
public class AdminOfferController {

    private final OfferApplicationService offers;

    public AdminOfferController(OfferApplicationService offers) {
        this.offers = offers;
    }

    @GetMapping
    public List<OfferCampaignResponse> list() {
        return offers.list();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public OfferCampaignResponse create(
            @Valid @RequestPart("campaign") OfferCampaignRequest campaign,
            @RequestPart(name = "banner", required = false) MultipartFile banner
    ) {
        return offers.create(campaign.toInput(), bytes(banner));
    }

    @PutMapping(path = "/{campaignId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OfferCampaignResponse update(
            @PathVariable UUID campaignId,
            @Valid @RequestPart("campaign") OfferCampaignRequest campaign,
            @RequestPart(name = "banner", required = false) MultipartFile banner
    ) {
        return offers.update(campaignId, campaign.toInput(), bytes(banner));
    }

    @PatchMapping("/{campaignId}/enabled")
    public OfferCampaignResponse setEnabled(@PathVariable UUID campaignId, @Valid @RequestBody EnabledRequest request) {
        return offers.setEnabled(campaignId, request.enabled());
    }

    @DeleteMapping("/{campaignId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID campaignId) {
        offers.delete(campaignId);
    }

    private static byte[] bytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new InvalidOfferException("Banner image could not be read");
        }
    }

    public record EnabledRequest(@NotNull Boolean enabled) {
    }
}
