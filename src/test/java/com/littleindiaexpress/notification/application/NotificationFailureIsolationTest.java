package com.littleindiaexpress.notification.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.application.port.out.NotificationRepository;
import com.littleindiaexpress.notification.application.service.NotificationApplicationService;
import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationStatus;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationFailureIsolationTest {

    @Test
    void rejectedSmsKeepsTheSentEmailAndDoesNotReplayTheEvent() {
        UUID customerId = UUID.randomUUID();
        NotificationRepository notifications = mock(NotificationRepository.class);
        FindCustomerContactUseCase customers = mock(FindCustomerContactUseCase.class);
        PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
        when(notifications.findActiveTemplatesByEventType("OrderPlaced"))
                .thenReturn(List.of(template("EMAIL"), template("SMS")));
        when(customers.findByCustomerId(customerId))
                .thenReturn(Optional.of(new CustomerContact(customerId, "Asha", "asha@example.com", "+14415550100")));
        NotificationApplicationService service = new NotificationApplicationService(
                notifications,
                List.of(channel("EMAIL", false), channel("SMS", true)),
                customers,
                mock(FindOrderUseCase.class),
                new ObjectMapper(),
                Clock.systemUTC(),
                transactions,
                true,
                "resend",
                true,
                "twilio"
        );

        service.process(new OutboxMessage(
                UUID.randomUUID(),
                "Order",
                "1",
                "OrderPlaced",
                "{\"customerId\":\"" + customerId + "\",\"orderNumber\":\"LIE-1\",\"totalMinor\":1000,\"currency\":\"USD\"}",
                Instant.now()
        ));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, times(2)).update(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(Notification::channel, Notification::status)
                .containsExactly(tuple("EMAIL", NotificationStatus.SENT), tuple("SMS", NotificationStatus.FAILED));
        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactions, times(2)).getTransaction(definition.capture());
        assertThat(definition.getValue().getPropagationBehavior())
                .isEqualTo(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        verify(transactions, never()).rollback(any());
    }

    @Test
    void cancelledOrderSendsOneEmailToTheCustomerOnTheOrder() {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        NotificationRepository notifications = mock(NotificationRepository.class);
        FindCustomerContactUseCase customers = mock(FindCustomerContactUseCase.class);
        FindOrderUseCase orders = mock(FindOrderUseCase.class);
        when(notifications.findActiveTemplatesByEventType("OrderCancelled")).thenReturn(List.of(template("EMAIL")));
        when(orders.findOrder(orderId)).thenReturn(Optional.of(new OrderSnapshot(
                orderId, "LIE-1", customerId, UUID.randomUUID(), "CANCELLED", 1000, "USD", null, List.of())));
        when(customers.findByCustomerId(customerId))
                .thenReturn(Optional.of(new CustomerContact(customerId, "Asha", "asha@example.com", null)));
        NotificationApplicationService service = new NotificationApplicationService(
                notifications, List.of(channel("EMAIL", false)), customers, orders, new ObjectMapper(),
                Clock.systemUTC(), mock(PlatformTransactionManager.class), true, "smtp", false, "twilio");

        service.process(new OutboxMessage(UUID.randomUUID(), "Order", "1", "OrderCancelled",
                "{\"orderId\":\"" + orderId + "\",\"orderNumber\":\"LIE-1\"}", Instant.now()));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, times(1)).update(saved.capture());
        assertThat(saved.getValue().recipient()).isEqualTo("asha@example.com");
        assertThat(saved.getValue().status()).isEqualTo(NotificationStatus.SENT);
    }

    private static NotificationTemplate template(String channel) {
        return new NotificationTemplate(UUID.randomUUID(), "T_" + channel, "OrderPlaced", channel, "Order", "Body", true);
    }

    private static NotificationChannel channel(String name, boolean rejects) {
        return new NotificationChannel() {
            @Override
            public boolean supports(String channel) {
                return name.equals(channel);
            }

            @Override
            public String send(Notification notification) {
                if (rejects) {
                    throw new IllegalStateException("Twilio rejected SMS");
                }
                return "sent";
            }
        };
    }
}
