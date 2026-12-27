package com.littleindiaexpress.shared.infrastructure.messaging;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HtmlEmailSenderTest {

    @Test
    void smtpSendsBothVersionsWithTheLogoInside() throws Exception {
        String raw = smtp("<p>Designed</p>");

        assertThat(raw).contains("text/plain", "Plain", "text/html", "<p>Designed</p>", "Content-ID: <lie-logo>", "image/jpeg");
    }

    @Test
    void smtpPlainEmailStaysPlain() throws Exception {
        assertThat(smtp(null)).contains("text/plain", "Plain").doesNotContain("text/html", "lie-logo");
    }

    @Test
    void resendSendsBothVersionsWithTheLogoInside() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer resend = MockRestServiceServer.bindTo(builder).build();
        resend.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(jsonPath("$.text").value("Plain"))
                .andExpect(jsonPath("$.html").value("<p>Designed</p>"))
                .andExpect(jsonPath("$.attachments[0].content_id").value("lie-logo"))
                .andExpect(jsonPath("$.attachments[0].content").isNotEmpty())
                .andRespond(withSuccess("{\"id\":\"1\"}", MediaType.APPLICATION_JSON));

        assertThat(new ResendEmailSender(builder, "key", "shop@example.com")
                .send("asha@example.com", "Subject", "Plain", "<p>Designed</p>").delivered()).isTrue();
        resend.verify();
    }

    private static String smtp(String html) throws Exception {
        AtomicReference<MimeMessage> sent = new AtomicReference<>();
        JavaMailSenderImpl mail = new JavaMailSenderImpl() {
            @Override
            public void send(MimeMessage message) {
                sent.set(message);
            }
        };
        new SmtpEmailSender(mail, "shop@example.com", "").send("asha@example.com", "Subject", "Plain", html);
        sent.get().saveChanges();
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        sent.get().writeTo(raw);
        return raw.toString();
    }
}
