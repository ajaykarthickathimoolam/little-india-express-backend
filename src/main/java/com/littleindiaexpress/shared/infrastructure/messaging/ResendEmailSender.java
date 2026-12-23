package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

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
        try {
            restClient.post()
                    .uri("/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(Map.of(
                            "from", fromAddress,
                            "to", List.of(to),
                            "subject", subject,
                            "text", body
                    ))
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
}
