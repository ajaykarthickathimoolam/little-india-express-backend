package com.littleindiaexpress.pricing.application.service;

import com.littleindiaexpress.catalogue.application.port.in.FindProductUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ProductSummary;
import com.littleindiaexpress.pricing.application.dto.OfferCampaignInput;
import com.littleindiaexpress.pricing.application.dto.OfferCampaignResponse;
import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.pricing.application.port.out.OfferRepository;
import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;
import com.littleindiaexpress.pricing.domain.model.OfferBanner;
import com.littleindiaexpress.pricing.domain.model.OfferCampaign;
import com.littleindiaexpress.pricing.domain.model.OfferItem;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OfferApplicationService {

    private final OfferRepository offers;
    private final FindProductUseCase products;
    private final GetCurrentPricesUseCase prices;
    private final Clock clock;

    public OfferApplicationService(
            OfferRepository offers,
            FindProductUseCase products,
            GetCurrentPricesUseCase prices,
            Clock clock
    ) {
        this.offers = offers;
        this.products = products;
        this.prices = prices;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<OfferCampaignResponse> list() {
        return toResponses(offers.findAll(), false);
    }

    @Transactional(readOnly = true)
    public List<OfferCampaignResponse> active() {
        return toResponses(offers.findLive(clock.instant()), true).stream()
                .filter(campaign -> !campaign.items().isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferBanner banner(UUID bannerId) {
        return offers.findBanner(bannerId)
                .orElseThrow(() -> new ResourceNotFoundException("Banner was not found"));
    }

    @Transactional
    public OfferCampaignResponse create(OfferCampaignInput input, byte[] bannerBytes) {
        OfferBanner banner = OfferBanner.upload(UUID.randomUUID(), bannerBytes);
        Instant now = clock.instant();
        OfferCampaign campaign = build(UUID.randomUUID(), input, banner.id(), now, now);
        if (!campaign.endsAt().isAfter(now)) {
            throw new InvalidOfferException("Expiry must be in the future");
        }
        offers.lockForWrite();
        validate(campaign);
        offers.save(campaign, banner);
        return toResponses(List.of(campaign), false).get(0);
    }

    @Transactional
    public OfferCampaignResponse update(UUID id, OfferCampaignInput input, byte[] bannerBytes) {
        OfferBanner banner = bannerBytes == null ? null : OfferBanner.upload(UUID.randomUUID(), bannerBytes);
        offers.lockForWrite();
        OfferCampaign existing = require(id);
        UUID bannerId = banner == null ? existing.bannerId() : banner.id();
        OfferCampaign campaign = build(id, input, bannerId, existing.createdAt(), clock.instant());
        validate(campaign);
        offers.save(campaign, banner);
        return toResponses(List.of(campaign), false).get(0);
    }

    @Transactional
    public OfferCampaignResponse setEnabled(UUID id, boolean enabled) {
        offers.lockForWrite();
        OfferCampaign campaign = require(id).withEnabled(enabled, clock.instant());
        if (enabled) {
            assertNoOverlap(campaign);
        }
        offers.save(campaign, null);
        return toResponses(List.of(campaign), false).get(0);
    }

    @Transactional
    public void delete(UUID id) {
        require(id);
        offers.delete(id);
    }

    private OfferCampaign require(UUID id) {
        return offers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Offer " + id + " was not found"));
    }

    private static OfferCampaign build(UUID id, OfferCampaignInput input, UUID bannerId, Instant createdAt, Instant now) {
        List<OfferItem> items = input.items() == null ? List.of() : input.items().stream()
                .map(item -> new OfferItem(item.productId(), item.title(), item.discountPercent()))
                .toList();
        return new OfferCampaign(id, input.title(), input.subtitle(), input.startsAt(), input.endsAt(),
                input.enabled(), bannerId, items, createdAt, now);
    }

    private void validate(OfferCampaign campaign) {
        Map<UUID, ProductSummary> catalogue = catalogue(List.of(campaign));
        Map<UUID, PriceResponse> base = basePrices(catalogue);
        for (OfferItem item : campaign.items()) {
            ProductSummary product = catalogue.get(item.productId());
            if (product == null) {
                throw new ResourceNotFoundException("Product " + item.productId() + " was not found");
            }
            if (!product.isPublished()) {
                throw new InvalidOfferException(product.name() + " must be published before it can be offered");
            }
            if (cheapest(product, base) == null) {
                throw new InvalidOfferException(product.name() + " needs a price before it can be offered");
            }
        }
        if (campaign.enabled()) {
            assertNoOverlap(campaign);
        }
    }

    private void assertNoOverlap(OfferCampaign campaign) {
        Set<UUID> wanted = campaign.items().stream().map(OfferItem::productId).collect(Collectors.toSet());
        for (OfferCampaign other : offers.findAll()) {
            if (other.id().equals(campaign.id()) || !other.enabled() || !campaign.overlaps(other)) {
                continue;
            }
            for (OfferItem item : other.items()) {
                if (wanted.contains(item.productId())) {
                    String name = products.findProducts(List.of(item.productId())).stream()
                            .map(ProductSummary::name).findFirst().orElse(item.title());
                    throw new InvalidOfferException(name + " is already in \"" + other.title() + "\" during those dates");
                }
            }
        }
    }

    private Map<UUID, ProductSummary> catalogue(List<OfferCampaign> campaigns) {
        Set<UUID> ids = new HashSet<>();
        campaigns.forEach(campaign -> campaign.items().forEach(item -> ids.add(item.productId())));
        return products.findProducts(ids).stream().collect(Collectors.toMap(ProductSummary::productId, Function.identity()));
    }

    private Map<UUID, PriceResponse> basePrices(Map<UUID, ProductSummary> catalogue) {
        List<UUID> variantIds = catalogue.values().stream().flatMap(product -> product.variantIds().stream()).toList();
        return prices.basePrices(variantIds).stream().collect(Collectors.toMap(PriceResponse::variantId, Function.identity()));
    }

    private static PriceResponse cheapest(ProductSummary product, Map<UUID, PriceResponse> base) {
        return product.variantIds().stream()
                .map(base::get)
                .filter(Objects::nonNull)
                .min(Comparator.comparingLong(PriceResponse::amountMinor))
                .orElse(null);
    }

    private List<OfferCampaignResponse> toResponses(List<OfferCampaign> campaigns, boolean shopOnly) {
        if (campaigns.isEmpty()) {
            return List.of();
        }
        Instant now = clock.instant();
        Map<UUID, ProductSummary> catalogue = catalogue(campaigns);
        Map<UUID, PriceResponse> base = basePrices(catalogue);
        return campaigns.stream().map(campaign -> new OfferCampaignResponse(
                campaign.id(),
                campaign.title(),
                campaign.subtitle(),
                campaign.startsAt(),
                campaign.endsAt(),
                campaign.enabled(),
                campaign.statusAt(now).name(),
                campaign.bannerId(),
                campaign.items().stream()
                        .map(item -> toItem(item, catalogue.get(item.productId()), base))
                        .filter(item -> !shopOnly || ("PUBLISHED".equals(item.productStatus())
                                && item.offerMinor() != null && item.offerMinor() < item.regularMinor()))
                        .toList()
        )).toList();
    }

    private static OfferCampaignResponse.Item toItem(OfferItem item, ProductSummary product, Map<UUID, PriceResponse> base) {
        if (product == null) {
            return new OfferCampaignResponse.Item(item.productId(), null, item.title(), null, null, "ARCHIVED",
                    item.title(), item.discountPercent(), null, null, null);
        }
        PriceResponse price = cheapest(product, base);
        return new OfferCampaignResponse.Item(
                product.productId(),
                product.categoryId(),
                product.name(),
                product.slug(),
                product.imageUrl(),
                product.status(),
                item.title(),
                item.discountPercent(),
                price == null ? null : price.variantId(),
                price == null ? null : price.amountMinor(),
                price == null ? null : OfferItem.discounted(price.amountMinor(), item.discountPercent())
        );
    }
}
