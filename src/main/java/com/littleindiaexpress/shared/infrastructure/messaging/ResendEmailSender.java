package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.EmailLayout;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnExpression("${lie.mail.enabled:false} && '${lie.mail.provider:smtp}'.equals('resend')")
public class ResendEmailSender implements EmailSender {

    private final RestClient restClient;
    private final String apiKey;
    private final String fromAddress;

    public ResendEmailSender(
            RestClient.Builder restClientBuilder,
            @Value("${lie.mail.resend-api-key:}") String apiKey,
            @Value("${lie.mail.from:}") String fromAddress
    ) {
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("MAIL_PROVIDER=resend requires RESEND_API_KEY");
        }
        if (!StringUtils.hasText(fromAddress) || !fromAddress.contains("@")) {
            throw new IllegalStateException("MAIL_PROVIDER=resend requires MAIL_FROM as a verified sender address");
        }
        this.restClient = restClientBuilder.baseUrl("https://api.resend.com").build();
        this.apiKey = apiKey.trim();
        this.fromAddress = fromAddress.trim();
    }

    @Override
    public SendResult send(String to, String subject, String body) {
        return send(to, subject, body, null);
    }

    @Override
    public SendResult send(String to, String subject, String text, String html) {
        Map<String, Object> email = new LinkedHashMap<>();
        email.put("from", fromAddress);
        email.put("to", List.of(to));
        email.put("subject", subject);
        email.put("text", text);
        if (html != null) {
            email.put("html", html);
            email.put("attachments", List.of(Map.of(
                    "filename", "logo.jpg",
                    "content", logoBase64(),
                    "content_id", EmailLayout.LOGO_CONTENT_ID
            )));
        }
        try {
            restClient.post()
                    .uri("/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(email)
                    .retrieve()
                    .toBodilessEntity();
            return new SendResult(true, "resend:" + to);
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException(
                    "Resend rejected email to " + to + ": " + exception.getStatusCode() + " " + exception.getResponseBodyAsString(),
                    exception
            );
        }
    }

    private static String logoBase64() {
        try {
            return Base64.getEncoder().encodeToString(new ClassPathResource(EmailLayout.LOGO_RESOURCE).getContentAsByteArray());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
