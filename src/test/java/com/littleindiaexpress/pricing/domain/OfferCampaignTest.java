package com.littleindiaexpress.pricing.domain;

import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;
import com.littleindiaexpress.pricing.domain.model.OfferBanner;
import com.littleindiaexpress.pricing.domain.model.OfferCampaign;
import com.littleindiaexpress.pricing.domain.model.OfferItem;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfferCampaignTest {

    private static final Instant START = Instant.parse("2026-12-28T09:00:00Z");
    private static final Instant END = START.plus(Duration.ofDays(7));

    private static OfferCampaign campaign(Instant start, Instant end, boolean enabled) {
        return new OfferCampaign(UUID.randomUUID(), "Mega Savings", " ", start, end, enabled, UUID.randomUUID(),
                List.of(new OfferItem(UUID.randomUUID(), "Basmati deal", 20)), START, START);
    }

    @Test
    void discountIsRoundedToTheNearestCent() {
        assertThat(OfferItem.discounted(1000, 20)).isEqualTo(800);
        assertThat(OfferItem.discounted(999, 15)).isEqualTo(849);
        assertThat(OfferItem.discounted(10, 1)).isEqualTo(9);
        assertThat(OfferItem.discounted(1, 50)).isEqualTo(1);
    }

    @Test
    void discountMustBeWithinRange() {
        assertThatThrownBy(() -> new OfferItem(UUID.randomUUID(), "Deal", 0)).isInstanceOf(InvalidOfferException.class);
        assertThatThrownBy(() -> new OfferItem(UUID.randomUUID(), "Deal", 91)).isInstanceOf(InvalidOfferException.class);
    }

    @Test
    void campaignIsLiveOnlyInsideItsWindow() {
        OfferCampaign offer = campaign(START, END, true);
        assertThat(offer.subtitle()).isNull();
        assertThat(offer.isLiveAt(START.minusSeconds(1))).isFalse();
        assertThat(offer.statusAt(START.minusSeconds(1))).isEqualTo(OfferCampaign.Status.SCHEDULED);
        assertThat(offer.isLiveAt(START)).isTrue();
        assertThat(offer.statusAt(END.minusSeconds(1))).isEqualTo(OfferCampaign.Status.LIVE);
        assertThat(offer.isLiveAt(END)).isFalse();
        assertThat(offer.statusAt(END)).isEqualTo(OfferCampaign.Status.EXPIRED);

        OfferCampaign disabled = campaign(START, END, false);
        assertThat(disabled.isLiveAt(START)).isFalse();
        assertThat(disabled.statusAt(START)).isEqualTo(OfferCampaign.Status.DISABLED);
    }

    @Test
    void expiryMustFollowStartAndWindowsOverlapOnlyWhenShared() {
        assertThatThrownBy(() -> campaign(START, START, true)).isInstanceOf(InvalidOfferException.class);
        OfferCampaign first = campaign(START, END, true);
        assertThat(first.overlaps(campaign(END.minusSeconds(1), END.plusSeconds(60), true))).isTrue();
        assertThat(first.overlaps(campaign(END, END.plusSeconds(60), true))).isFalse();
    }

    @Test
    void bannerTypeComesFromFileContent() {
        assertThat(OfferBanner.upload(UUID.randomUUID(), new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}).contentType())
                .isEqualTo("image/jpeg");
        assertThat(OfferBanner.upload(UUID.randomUUID(), "RIFF0000WEBP".getBytes(StandardCharsets.US_ASCII)).contentType())
                .isEqualTo("image/webp");
        assertThatThrownBy(() -> OfferBanner.upload(UUID.randomUUID(), "<svg/>".getBytes(StandardCharsets.US_ASCII)))
                .isInstanceOf(InvalidOfferException.class);
    }
}
