package com.littleindiaexpress.delivery.application;

import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import com.littleindiaexpress.delivery.application.port.out.DeliveryRepository;
import com.littleindiaexpress.delivery.application.service.DeliveryApplicationService;
import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAddress;
import com.littleindiaexpress.delivery.domain.policy.DeliveryOtpHasher;
import com.littleindiaexpress.fulfilment.application.port.in.FindFulfilmentUseCase;
import com.littleindiaexpress.identity.application.port.in.FindDeliveryDriversUseCase;
import com.littleindiaexpress.inventory.application.port.in.ManageReservationUseCase;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.payment.application.port.in.CreatePaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.GetPaymentUseCase;
import com.littleindiaexpress.payment.application.port.in.RecordCodCollectionUseCase;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeliveryOtpVisibilityTest {

    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");

    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final FindOrderUseCase orders = mock(FindOrderUseCase.class);
    private final GetPaymentUseCase payments = mock(GetPaymentUseCase.class);
    private final FindCustomerContactUseCase customers = mock(FindCustomerContactUseCase.class);
    private final DeliveryOtpSender otpSender = mock(DeliveryOtpSender.class);
    private final DeliveryApplicationService service = new DeliveryApplicationService(
            deliveries,
            mock(FindFulfilmentUseCase.class),
            orders,
            mock(RecordCodCollectionUseCase.class),
            payments,
            mock(CreatePaymentUseCase.class),
            customers,
            mock(ManageReservationUseCase.class),
            mock(FindDeliveryDriversUseCase.class),
            otpSender,
            mock(OutboxWriter.class),
            Clock.fixed(NOW, ZoneOffset.UTC),
            mock(PlatformTransactionManager.class)
    );

    private Delivery delivery;

    @BeforeEach
    void outForDelivery() {
        UUID customerId = UUID.randomUUID();
        delivery = Delivery.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "LIE-1",
                UUID.randomUUID(),
                new DeliveryAddress("Asha", "+14415550100", "1 Front St", null, "Hamilton", "Pembroke", "HM 11"),
                NOW
        );
        delivery.assign(UUID.randomUUID(), "Ravi Kumar", NOW);
        delivery.dispatch(NOW);

        OrderSnapshot order = mock(OrderSnapshot.class);
        when(order.customerId()).thenReturn(customerId);
        when(order.lines()).thenReturn(List.of());
        when(orders.findOrder(delivery.orderId())).thenReturn(Optional.of(order));
        when(deliveries.findById(delivery.id())).thenReturn(Optional.of(delivery));
        when(customers.findByCustomerId(customerId))
                .thenReturn(Optional.of(new CustomerContact(customerId, "Asha", "asha@example.com", "+14415550100")));
    }

    @Test
    void codeStaysHiddenWhenNoMessageWentOut() {
        when(otpSender.deliver(any(), any(), any(), any(), any()))
                .thenReturn(new DeliveryOtpSender.OtpDeliveryResult(null, false));

        DeliveryResponse response = service.resendCodOtp(delivery.id());

        assertThat(response.codOtpCode()).isNull();
        assertThat(response.otpSmsSent()).isFalse();
        assertThat(response.codOtpEmailed()).isFalse();
    }

    @Test
    void remembersWhichChannelsAcceptedTheCode() {
        when(otpSender.deliver(any(), any(), any(), any(), any()))
                .thenReturn(new DeliveryOtpSender.OtpDeliveryResult("SM1", true));

        DeliveryResponse response = service.resendCodOtp(delivery.id());

        assertThat(response.otpSmsSent()).isTrue();
        assertThat(response.codOtpEmailed()).isTrue();
        assertThat(response.codOtpCode()).isNull();
        assertThat(response.otpResendsRemaining()).isEqualTo(Delivery.MAX_OTP_SENDS - 1);
    }

    @Test
    void storeCodeIsReturnedUnsentAndVerifies() {
        DeliveryResponse response = service.issueOtpForStore(delivery.id(), UUID.randomUUID());

        assertThat(response.codOtpCode()).matches("\\d{6}");
        delivery.verifyCodOtp(DeliveryOtpHasher.hash(delivery.id(), response.codOtpCode()), NOW.plusSeconds(60));
        assertThat(delivery.codOtpVerifiedAt()).isNotNull();
        verifyNoInteractions(otpSender);
    }
}
