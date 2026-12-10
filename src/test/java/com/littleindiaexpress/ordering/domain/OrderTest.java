package com.littleindiaexpress.ordering.domain;

import com.littleindiaexpress.ordering.domain.exception.InvalidOrderStateException;
import com.littleindiaexpress.ordering.domain.model.DeliverySnapshot;
import com.littleindiaexpress.ordering.domain.model.Order;
import com.littleindiaexpress.ordering.domain.model.OrderActor;
import com.littleindiaexpress.ordering.domain.model.OrderLine;
import com.littleindiaexpress.ordering.domain.model.OrderStatus;
import com.littleindiaexpress.ordering.domain.model.OrderStatusChange;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    private static final Instant NOW = Instant.parse("2026-12-09T12:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-09T13:00:00Z");
    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();
    private static final UUID STAFF = UUID.randomUUID();

    @Test
    void placeCopiesTheDeliveryAddressAndTotalsTheLines() {
        Order order = placedOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.total().amountMinor()).isEqualTo(2398);
        assertThat(order.delivery().line1()).isEqualTo("12 Spice Lane");
        assertThat(order.placement().from()).isNull();
        assertThat(order.placement().to()).isEqualTo(OrderStatus.PLACED);
    }

    @Test
    void shopperCanCancelBeforeTheStoreConfirms() {
        Order order = placedOrder();
        OrderStatusChange change = order.cancel(OrderActor.customer(USER), null, LATER);

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(change.reason()).isEqualTo("Cancelled by the customer");
    }

    @Test
    void shopperCannotCancelAfterTheStoreConfirms() {
        Order order = placedOrder();
        order.confirm(OrderActor.staff(STAFF), LATER);

        assertThatThrownBy(() -> order.cancel(OrderActor.customer(USER), null, LATER.plusSeconds(60)))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessageContaining("confirmed");
    }

    @Test
    void staffCanConfirmAndThenCancel() {
        Order order = placedOrder();
        order.confirm(OrderActor.staff(STAFF), LATER);
        OrderStatusChange change = order.cancel(OrderActor.staff(STAFF), "Customer asked to cancel", LATER.plusSeconds(30));

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(change.from()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(change.reason()).isEqualTo("Customer asked to cancel");
    }

    private Order placedOrder() {
        return Order.place(
                UUID.randomUUID(),
                "LIE-100001",
                CUSTOMER,
                USER,
                List.of(OrderLine.of(
                        1,
                        UUID.randomUUID(),
                        "BAS-5KG",
                        "Royal Basmati",
                        "5 kg",
                        Money.usd(1199),
                        2,
                        UUID.randomUUID()
                )),
                new DeliverySnapshot("Asha", "555-0100", "12 Spice Lane", null, "Austin", "TX", "78701"),
                "checkout-1",
                NOW
        );
    }
}
