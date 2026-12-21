package com.littleindiaexpress.delivery.infrastructure.mail;

import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Iterator;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryOtpEmailSenderTest {

    @Test
    void whenChannelsDisabledReturnsFalseAndDoesNotRequireSender() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                emptyProvider(),
                "noreply@littleindiaexpress.local",
                "",
                false,
                false
        );

        DeliveryOtpSender.OtpDeliveryResult result = sender.deliver(
                "+15550100",
                "buyer@example.com",
                "Buyer",
                "LIE-1",
                "123456"
        );

        assertThat(result.smsSent()).isFalse();
        assertThat(result.emailed()).isFalse();
    }

    @Test
    void whenMailEnabledButSenderMissingDoesNotFailHard() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                emptyProvider(),
                "noreply@littleindiaexpress.local",
                "seller@gmail.com",
                true,
                false
        );

        DeliveryOtpSender.OtpDeliveryResult result = sender.deliver(
                null,
                "buyer@example.com",
                "Buyer",
                "LIE-1",
                "123456"
        );

        assertThat(result.emailed()).isFalse();
        assertThat(result.smsSent()).isFalse();
    }

    private static ObjectProvider<JavaMailSender> emptyProvider() {
        return new ObjectProvider<>() {
            @Override
            public JavaMailSender getObject() throws BeansException {
                throw new BeansException("none") {
                };
            }

            @Override
            public JavaMailSender getObject(Object... args) throws BeansException {
                return getObject();
            }

            @Override
            public JavaMailSender getIfAvailable() {
                return null;
            }

            @Override
            public JavaMailSender getIfAvailable(Supplier<JavaMailSender> defaultSupplier) {
                return defaultSupplier.get();
            }

            @Override
            public void ifAvailable(Consumer<JavaMailSender> dependencyConsumer) {
            }

            @Override
            public JavaMailSender getIfUnique() {
                return null;
            }

            @Override
            public JavaMailSender getIfUnique(Supplier<JavaMailSender> defaultSupplier) {
                return defaultSupplier.get();
            }

            @Override
            public void ifUnique(Consumer<JavaMailSender> dependencyConsumer) {
            }

            @Override
            public Stream<JavaMailSender> stream() {
                return Stream.empty();
            }

            @Override
            public Stream<JavaMailSender> orderedStream() {
                return Stream.empty();
            }

            @Override
            public Iterator<JavaMailSender> iterator() {
                return Stream.<JavaMailSender>empty().iterator();
            }
        };
    }
}
