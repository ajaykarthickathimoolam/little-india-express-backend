package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TwilioSmsSenderTest {

    private static final String MESSAGES = "https://api.twilio.com/2010-04-01/Accounts/AC1/Messages";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer twilio = MockRestServiceServer.bindTo(builder).build();
    private final TwilioSmsSender sender = new TwilioSmsSender(builder, "AC1", "token", "LittleIndia", "1441");

    @Test
    void sendsToBermudaNumberAndKeepsMessageId() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", "+14415550100");
        form.add("From", "LittleIndia");
        form.add("Body", "hello");
        twilio.expect(requestTo(MESSAGES + ".json"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formData(form))
                .andRespond(withSuccess("{\"sid\":\"SM1\",\"status\":\"queued\"}", MediaType.APPLICATION_JSON));

        SmsSender.SendResult result = sender.send("555-0100", "hello");

        assertThat(result.delivered()).isTrue();
        assertThat(result.messageId()).isEqualTo("SM1");
        twilio.verify();
    }

    @Test
    void refusesInvalidNumberWithoutCallingTwilio() {
        assertThatThrownBy(() -> sender.send("12", "hello")).hasMessageContaining("not a valid number");
        twilio.verify();
    }

    @ParameterizedTest
    @CsvSource({"delivered,DELIVERED", "sent,PENDING", "queued,PENDING", "undelivered,FAILED", "failed,FAILED", "odd,UNKNOWN"})
    void readsDeliveryStatus(String twilioStatus, SmsSender.Status expected) {
        twilio.expect(requestTo(MESSAGES + "/SM1.json"))
                .andRespond(withSuccess("{\"status\":\"" + twilioStatus + "\",\"error_code\":null}", MediaType.APPLICATION_JSON));

        assertThat(sender.status("SM1")).isEqualTo(expected);
    }

    @Test
    void statusLookupFailureIsUnknown() {
        twilio.expect(requestTo(MESSAGES + "/SM1.json")).andRespond(withServerError());

        assertThat(sender.status("SM1")).isEqualTo(SmsSender.Status.UNKNOWN);
    }
}
