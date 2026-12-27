package com.littleindiaexpress.shared.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.littleindiaexpress.shared.application.messaging.PhoneNumbers;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@ConditionalOnExpression("${lie.sms.enabled:false} && '${lie.sms.provider:twilio}'.equals('twilio')")
public class TwilioSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(TwilioSmsSender.class);

    private final RestClient restClient;
    private final String accountSid;
    private final String sender;
    private final String defaultCountryCode;

    public TwilioSmsSender(
            RestClient.Builder restClientBuilder,
            @Value("${lie.sms.twilio-account-sid:}") String accountSid,
            @Value("${lie.sms.twilio-auth-token:}") String authToken,
            @Value("${lie.sms.from:}") String sender,
            @Value("${lie.sms.default-country-code:}") String defaultCountryCode
    ) {
        if (!StringUtils.hasText(accountSid) || !StringUtils.hasText(authToken)) {
            throw new IllegalStateException("SMS_ENABLED=true requires TWILIO_ACCOUNT_SID and TWILIO_AUTH_TOKEN");
        }
        if (!StringUtils.hasText(sender)) {
            throw new IllegalStateException("SMS_ENABLED=true requires SMS_FROM as a Twilio number or sender name");
        }
        this.accountSid = accountSid.trim();
        this.sender = sender.trim();
        this.defaultCountryCode = defaultCountryCode;
        this.restClient = restClientBuilder
                .baseUrl("https://api.twilio.com")
                .defaultHeaders(headers -> headers.setBasicAuth(this.accountSid, authToken.trim()))
                .build();
    }

    @Override
    public SendResult send(String phone, String body) {
        String to = PhoneNumbers.normalize(phone, defaultCountryCode);
        if (to == null) {
            throw new IllegalStateException("SMS recipient phone is missing or not a valid number");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", to);
        form.add("From", sender);
        form.add("Body", body);
        try {
            JsonNode response = restClient.post()
                    .uri("/2010-04-01/Accounts/{sid}/Messages.json", accountSid)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
            String messageId = response == null ? "" : response.path("sid").asText("");
            if (messageId.isBlank()) {
                throw new IllegalStateException("Twilio did not return a message id for SMS to " + to);
            }
            return new SendResult(true, "twilio:" + messageId, messageId);
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException(
                    "Twilio rejected SMS to " + to + ": " + exception.getStatusCode() + " " + exception.getResponseBodyAsString(),
                    exception
            );
        }
    }

    @Override
    public Status status(String messageId) {
        try {
            JsonNode response = restClient.get()
                    .uri("/2010-04-01/Accounts/{sid}/Messages/{messageId}.json", accountSid, messageId)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                return Status.UNKNOWN;
            }
            Status status = switch (response.path("status").asText("")) {
                case "delivered", "read" -> Status.DELIVERED;
                case "undelivered", "failed", "canceled" -> Status.FAILED;
                case "accepted", "scheduled", "queued", "sending", "sent" -> Status.PENDING;
                default -> Status.UNKNOWN;
            };
            if (status == Status.FAILED) {
                log.warn("Twilio could not deliver SMS {} errorCode={}", messageId, response.path("error_code").asText("none"));
            }
            return status;
        } catch (RestClientException exception) {
            log.warn("Could not look up SMS {}: {}", messageId, exception.getMessage());
            return Status.UNKNOWN;
        }
    }
}
