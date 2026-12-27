package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.policy.TemplateRenderer;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.shared.application.messaging.EmailLayout;
import com.littleindiaexpress.shared.application.messaging.EmailLayout.Button;
import com.littleindiaexpress.shared.application.messaging.EmailLayout.Tone;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Turns a saved order notification into the designed email. The saved text stays the message paragraph. */
@Component
public class OrderEmailComposer {

    private static final String FONT = "font-family:Arial,Helvetica,sans-serif;";

    private final FindOrderUseCase orders;
    private final String storeUrl;

    public OrderEmailComposer(FindOrderUseCase orders, @Value("${lie.store-url}") String storeUrl) {
        this.orders = orders;
        this.storeUrl = EmailLayout.trimTrailingSlash(storeUrl);
    }

    public String compose(Notification notification) {
        OrderSnapshot order = notification.orderId() == null
                ? null
                : orders.findOrder(notification.orderId()).orElse(null);
        Button viewOrder = order == null ? null : new Button("View your order", storeUrl + "/orders/" + order.orderId());
        Button contact = new Button("Contact us", storeUrl + "/contact");

        return switch (notification.eventType()) {
            case "OrderPlaced" -> page(notification, Tone.GOOD, "Order received", "Thanks for your order",
                    order == null ? "" : items(order, true) + address(order, true), viewOrder);
            case "OrderConfirmed" -> page(notification, Tone.GOOD, "Order confirmed", "Your order is confirmed",
                    order == null ? "" : items(order, true), viewOrder);
            case "DeliveryDispatched" -> page(notification, Tone.GOOD, "Out for delivery", "Your order is on its way",
                    order == null ? "" : address(order, false), viewOrder);
            case "DeliveryCompleted" -> page(notification, Tone.GOOD, "Delivered", "Your order has arrived",
                    order == null ? "" : items(order, false), viewOrder);
            case "DeliveryFailed" -> page(notification, Tone.PROBLEM, "Not delivered", "We missed you",
                    title("What happens next")
                            + text("The store will contact you using the phone number on your order. "
                            + "If that number has changed, please tell us."), contact);
            case "OrderCancelled" -> page(notification, Tone.PROBLEM, "Order cancelled", "Your order was cancelled",
                    order == null ? "" : items(order, false), contact);
            default -> page(notification, Tone.GOOD, "Order update", notification.subject(), "", viewOrder);
        };
    }

    private String page(Notification notification, Tone tone, String status, String heading, String card, Button button) {
        return EmailLayout.render(storeUrl, tone, status, heading, notification.body(), card, button);
    }

    private static String items(OrderSnapshot order, boolean withPrices) {
        String rows = order.lines().stream()
                .map(line -> item(line, withPrices ? TemplateRenderer.formatMoney(line.lineTotalMinor(), order.currency()) : ""))
                .collect(Collectors.joining());
        String total = !withPrices ? "" : """
                <tr>
                <td style="padding:14px 0 0;border-top:1px solid #D5DAE5;%1$sfont-size:18px;font-weight:bold;line-height:24px;color:#0B1F4A;">Total</td>
                <td align="right" style="padding:14px 0 0;border-top:1px solid #D5DAE5;%1$sfont-size:18px;font-weight:bold;line-height:24px;color:#0B1F4A;white-space:nowrap;">%2$s</td>
                </tr>
                """.formatted(FONT, EmailLayout.escape(TemplateRenderer.formatMoney(order.totalMinor(), order.currency())));
        return title("Order " + order.orderNumber())
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">"
                + rows + total + "</table>";
    }

    private static String item(OrderSnapshot.Line line, String price) {
        return """
                <tr>
                <td style="padding:10px 12px 10px 0;%1$sfont-size:16px;line-height:22px;color:#1A1C19;">%2$s<br><span style="font-size:14px;line-height:20px;color:#5C6470;">%3$s, quantity %4$d</span></td>
                <td align="right" valign="top" style="padding:10px 0;%1$sfont-size:16px;line-height:22px;color:#1A1C19;white-space:nowrap;">%5$s</td>
                </tr>
                """.formatted(
                FONT,
                EmailLayout.escape(line.productName()),
                EmailLayout.escape(line.variantLabel()),
                line.quantity(),
                EmailLayout.escape(price)
        );
    }

    private static String address(OrderSnapshot order, boolean belowItems) {
        OrderSnapshot.Delivery delivery = order.delivery();
        String cityLine = Stream.of(delivery.city(), delivery.region(), delivery.postalCode())
                .filter(OrderEmailComposer::hasText)
                .collect(Collectors.joining(", "));
        String lines = Stream.of(delivery.recipientName(), delivery.line1(), delivery.line2(), cityLine)
                .filter(OrderEmailComposer::hasText)
                .map(EmailLayout::escape)
                .collect(Collectors.joining("<br>"));
        String gap = belowItems ? "<div style=\"height:24px;font-size:0;line-height:24px;\">&nbsp;</div>" : "";
        return gap + title("Delivering to") + paragraph(lines);
    }

    private static String title(String value) {
        return "<p style=\"margin:0 0 4px;" + FONT + "font-size:16px;font-weight:bold;line-height:22px;color:#0B1F4A;\">"
                + EmailLayout.escape(value) + "</p>";
    }

    private static String text(String value) {
        return paragraph(EmailLayout.escape(value));
    }

    private static String paragraph(String html) {
        return "<p style=\"margin:0;" + FONT + "font-size:16px;line-height:24px;color:#1A1C19;\">" + html + "</p>";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
