package com.littleindiaexpress.inventory.infrastructure.scheduling;

import com.littleindiaexpress.inventory.application.port.in.ExpireReservationsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);
    private static final int BATCH_SIZE = 100;

    private final ExpireReservationsUseCase expireReservations;

    public ReservationExpiryJob(ExpireReservationsUseCase expireReservations) {
        this.expireReservations = expireReservations;
    }

    @Scheduled(
            initialDelayString = "${lie.inventory.reservation-expiry-delay:PT1M}",
            fixedDelayString = "${lie.inventory.reservation-expiry-delay:PT1M}"
    )
    public void expireDueReservations() {
        int expired = expireReservations.expireDue(BATCH_SIZE);
        if (expired > 0) {
            log.info("Expired {} stock reservations", expired);
        }
    }
}
