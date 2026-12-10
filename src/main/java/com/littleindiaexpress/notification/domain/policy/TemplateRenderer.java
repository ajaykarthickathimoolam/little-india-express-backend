package com.littleindiaexpress.notification.domain.policy;

import com.littleindiaexpress.notification.domain.model.NotificationTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TemplateRenderer {

    private TemplateRenderer() {
    }

    public static Map<String, String> variables(
            String recipientName,
            String orderNumber,
            Long totalMinor,
            String currency,
            String driverName
    ) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("recipientName", recipientName == null || recipientName.isBlank() ? "there" : recipientName.trim());
        values.put("orderNumber", orderNumber == null ? "" : orderNumber);
        values.put("totalFormatted", formatMoney(totalMinor, currency));
        values.put(
                "driverClause",
                driverName == null || driverName.isBlank() ? "" : " with " + driverName.trim()
        );
        return values;
    }

    public static String subject(NotificationTemplate template, Map<String, String> variables) {
        return template.renderSubject(variables);
    }

    public static String body(NotificationTemplate template, Map<String, String> variables) {
        return template.renderBody(variables);
    }

    private static String formatMoney(Long amountMinor, String currency) {
        if (amountMinor == null) {
            return "";
        }
        long dollars = amountMinor / 100;
        long cents = Math.abs(amountMinor % 100);
        if (currency == null || "USD".equals(currency)) {
            return String.format("$%d.%02d", dollars, cents);
        }
        return amountMinor + " " + currency;
    }
}
