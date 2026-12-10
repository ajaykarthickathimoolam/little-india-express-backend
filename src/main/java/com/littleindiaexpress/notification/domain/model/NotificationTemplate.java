package com.littleindiaexpress.notification.domain.model;

import java.util.Map;
import java.util.UUID;

public record NotificationTemplate(
        UUID id,
        String code,
        String eventType,
        String channel,
        String subjectTemplate,
        String bodyTemplate,
        boolean active
) {

    public String renderSubject(Map<String, String> variables) {
        return render(subjectTemplate, variables);
    }

    public String renderBody(Map<String, String> variables) {
        return render(bodyTemplate, variables);
    }

    private static String render(String template, Map<String, String> variables) {
        String result = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }
}
