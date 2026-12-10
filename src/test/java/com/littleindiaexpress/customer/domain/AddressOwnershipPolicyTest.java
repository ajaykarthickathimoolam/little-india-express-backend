package com.littleindiaexpress.customer.domain;

import com.littleindiaexpress.customer.domain.exception.AddressNotOwnedException;
import com.littleindiaexpress.customer.domain.model.Address;
import com.littleindiaexpress.customer.domain.policy.AddressOwnershipPolicy;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AddressOwnershipPolicyTest {

    private final AddressOwnershipPolicy policy = new AddressOwnershipPolicy();

    @Test
    void rejectsAnAddressThatBelongsToSomeoneElse() {
        UUID owner = UUID.randomUUID();
        UUID someoneElse = UUID.randomUUID();
        Address address = Address.create(
                UUID.randomUUID(),
                owner,
                "12 Spice Street",
                null,
                "Jersey City",
                "NJ",
                "07302",
                Instant.parse("2026-12-09T10:00:00Z")
        );

        assertThatThrownBy(() -> policy.assertOwned(someoneElse, address))
                .isInstanceOf(AddressNotOwnedException.class);
        assertThatCode(() -> policy.assertOwned(owner, address)).doesNotThrowAnyException();
    }
}
