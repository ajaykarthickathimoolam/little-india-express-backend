package com.littleindiaexpress.fulfilment.domain;

import com.littleindiaexpress.fulfilment.domain.exception.InvalidFulfilmentStateException;
import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentLine;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FulfilmentTest {

    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");
    private static final UUID VARIANT = UUID.randomUUID();

    @Test
    void pickPackAndReadyFollowInOrder() {
        Fulfilment fulfilment = started();
        fulfilment.markAllPicked(NOW);
        assertThat(fulfilment.status()).isEqualTo(FulfilmentStatus.PICKED);

        fulfilment.pack(NOW.plusSeconds(60));
        assertThat(fulfilment.status()).isEqualTo(FulfilmentStatus.PACKED);

        fulfilment.readyForDispatch(NOW.plusSeconds(120));
        assertThat(fulfilment.status()).isEqualTo(FulfilmentStatus.READY_FOR_DISPATCH);
        assertThat(fulfilment.readyAt()).isEqualTo(NOW.plusSeconds(120));
    }

    @Test
    void cannotPackBeforeEveryLineIsPicked() {
        Fulfilment fulfilment = started();
        assertThatThrownBy(() -> fulfilment.pack(NOW))
                .isInstanceOf(InvalidFulfilmentStateException.class)
                .hasMessageContaining("Pick every line");
    }

    private Fulfilment started() {
        return Fulfilment.start(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "LIE-100010",
                List.of(new FulfilmentLine(
                        UUID.randomUUID(), VARIANT, "BAS-5KG", "Basmati", "5 kg", 2, false)),
                NOW
        );
    }
}
