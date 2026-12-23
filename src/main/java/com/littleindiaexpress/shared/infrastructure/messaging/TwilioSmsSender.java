package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.PhoneNumbers;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@ConditionalOnExpression("${lie.sms.enabled:false} && '${lie.sms.provider:twilio}'.equals('twilio')")
public class TwilioSmsSender implements SmsSender {

    private final RestClient restClient;
    private final String accountSid;
    private final String fromNumber;
    private final String defaultCountryCode;

    public TwilioSmsSender(
            RestClient.Builder restClientBuilder,
            @Value("${lie.sms.twilio-account-sid:}") String accountSid,
            @Value("${lie.sms.twilio-auth-token:}") String authToken,
            @Value("${lie.sms.from:}") String fromNumber,
            @Value("${lie.sms.default-country-code:}") String defaultCountryCode
    ) {
        if (!StringUtils.hasText(accountSid) || !StringUtils.hasText(authToken)) {
            throw new IllegalStateException("SMS_ENABLED=true requires TWILIO_ACCOUNT_SID and TWILIO_AUTH_TOKEN");
        }
        if (!StringUtils.hasText(fromNumber)) {
            throw new IllegalStateException("SMS_ENABLED=true requires SMS_FROM as the Twilio sending number");
        }
        this.accountSid = accountSid.trim();
        this.fromNumber = fromNumber.trim();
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
            throw new IllegalStateException("SMS recipient phone is missing");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", to);
        form.add("From", fromNumber);
        form.add("Body", body);
        try {
            restClient.post()
                    .uri("/2010-04-01/Accounts/{sid}/Messages.json", accountSid)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
            return new SendResult(true, "twilio:" + to);
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException(
                    "Twilio rejected SMS to " + to + ": " + exception.getStatusCode() + " " + exception.getResponseBodyAsString(),
                    exception
            );
        }
    }
}
