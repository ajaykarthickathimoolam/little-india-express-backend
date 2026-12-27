package com.littleindiaexpress.pricing.domain;

import com.littleindiaexpress.pricing.domain.exception.InvalidPriceException;
import com.littleindiaexpress.pricing.domain.model.VariantPrice;
import com.littleindiaexpress.pricing.domain.policy.PriceSchedule;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PriceScheduleTest {

    private static final UUID PRICE_LIST = UUID.randomUUID();
    private static final UUID VARIANT = UUID.randomUUID();
    private static final Instant MONDAY = Instant.parse("2026-12-07T09:00:00Z");
    private static final Instant WEDNESDAY = Instant.parse("2026-12-09T09:00:00Z");

    private final PriceSchedule schedule = new PriceSchedule();

    @Test
    void firstPriceOpensWithoutClosingAnything() {
        PriceSchedule.PriceChange change = schedule.change(
                Optional.empty(), UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), null, MONDAY);

        assertThat(change.closed()).isEmpty();
        assertThat(change.opened().isOpen()).isTrue();
        assertThat(change.event().previousAmountMinor()).isNull();
        assertThat(change.event().newAmountMinor()).isEqualTo(1250);
    }

    @Test
    void newPriceStartsExactlyWhenTheOldOneEnds() {
        VariantPrice current = new VariantPrice(UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), null, MONDAY, null);

        PriceSchedule.PriceChange change = schedule.change(
                Optional.of(current), UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1199), 1499L, WEDNESDAY);

        assertThat(change.closed()).hasValueSatisfying(closed -> assertThat(closed.effectiveTo()).isEqualTo(WEDNESDAY));
        assertThat(change.opened().effectiveFrom()).isEqualTo(WEDNESDAY);
        assertThat(change.opened().compareAtMinor()).isEqualTo(1499L);
        assertThat(change.event().previousAmountMinor()).isEqualTo(1250);
    }

    @Test
    void rejectsAZeroPriceAndAnUnchangedPrice() {
        assertThatThrownBy(() -> schedule.change(
                Optional.empty(), UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(0), null, MONDAY))
                .isInstanceOf(InvalidPriceException.class);

        VariantPrice current = new VariantPrice(UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), null, MONDAY, null);
        assertThatThrownBy(() -> schedule.change(
                Optional.of(current), UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), null, WEDNESDAY))
                .isInstanceOf(InvalidPriceException.class);
    }

    @Test
    void allowsASaleToStartWithoutChangingTheSellingPrice() {
        VariantPrice current = new VariantPrice(UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), null, MONDAY, null);

        PriceSchedule.PriceChange change = schedule.change(
                Optional.of(current), UUID.randomUUID(), PRICE_LIST, VARIANT, Money.usd(1250), 1599L, WEDNESDAY);

        assertThat(change.opened().price().amountMinor()).isEqualTo(1250);
        assertThat(change.opened().compareAtMinor()).isEqualTo(1599L);
    }
}
