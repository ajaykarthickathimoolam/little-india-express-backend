package com.littleindiaexpress.delivery.infrastructure.mail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Iterator;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeliveryOtpEmailSenderTest {

    @Test
    void whenMailDisabledReturnsFalseAndDoesNotRequireSender() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                emptyProvider(),
                "noreply@littleindiaexpress.local",
                false
        );

        boolean emailed = sender.send("buyer@example.com", "Buyer", "LIE-1", "123456");

        assertThat(emailed).isFalse();
    }

    @Test
    void whenMailEnabledButSenderMissingFailsClosed() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                emptyProvider(),
                "noreply@littleindiaexpress.local",
                true
        );

        assertThatThrownBy(() -> sender.send("buyer@example.com", "Buyer", "LIE-1", "123456"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MAIL_ENABLED=true");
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
