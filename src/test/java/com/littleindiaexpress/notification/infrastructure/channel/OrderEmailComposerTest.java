package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderEmailComposerTest {

    private static final UUID ORDER_ID = UUID.randomUUID();

    @ParameterizedTest
    @CsvSource({
            "OrderPlaced,Thanks for your order,/orders/",
            "OrderConfirmed,Your order is confirmed,/orders/",
            "DeliveryDispatched,Your order is on its way,/orders/",
            "DeliveryCompleted,Your order has arrived,/orders/",
            "DeliveryFailed,We missed you,/contact",
            "OrderCancelled,Your order was cancelled,/contact"
    })
    void everyOrderEmailHasItsHeadingMessageAndButton(String eventType, String heading, String link) {
        String html = composer(Optional.of(order("Basmati Rice"))).compose(notification(eventType));

        assertThat(html)
                .contains(heading, "Message for Asha", "https://shop.example" + link, "cid:lie-logo")
                .doesNotContain("{{", "https://shop.example//");
    }

    @Test
    void placedEmailShowsItemsPricesTotalAndAddress() {
        String html = composer(Optional.of(order("Basmati Rice"))).compose(notification("OrderPlaced"));

        assertThat(html).contains("Basmati Rice", "1 kg, quantity 2", "$25.98", "$30.97", "12 Front Street", "Hamilton, HM 11");
    }

    @Test
    void escapesTextFromProductsAndCustomers() {
        String html = composer(Optional.of(order("<script>x</script>"))).compose(notification("OrderPlaced"));

        assertThat(html).contains("&lt;script&gt;").doesNotContain("<script>");
    }

    @Test
    void stillRendersWhenTheOrderIsMissing() {
        String html = composer(Optional.empty()).compose(notification("OrderPlaced"));

        assertThat(html).contains("Thanks for your order", "Message for Asha").doesNotContain("Delivering to", "/orders/");
    }

    private static OrderEmailComposer composer(Optional<OrderSnapshot> order) {
        return new OrderEmailComposer(id -> order, "https://shop.example/");
    }

    private static OrderSnapshot order(String productName) {
        return new OrderSnapshot(
                ORDER_ID, "LIE-1", UUID.randomUUID(), UUID.randomUUID(), "PLACED", 3097, "USD",
                new OrderSnapshot.Delivery("Asha", "+14415550100", "12 Front Street", null, "Hamilton", "", "HM 11"),
                List.of(
                        new OrderSnapshot.Line(UUID.randomUUID(), "S1", productName, "1 kg", 2, 2598, null),
                        new OrderSnapshot.Line(UUID.randomUUID(), "S2", "Masala Chai", "250 g", 1, 499, null)
                )
        );
    }

    private static Notification notification(String eventType) {
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(), "T", eventType, "EMAIL", "Subject", "Message for Asha", true);
        return Notification.draft(UUID.randomUUID(), eventType, template, "asha@example.com",
                "Subject", "Message for Asha", ORDER_ID, "LIE-1", Instant.now());
    }
}
