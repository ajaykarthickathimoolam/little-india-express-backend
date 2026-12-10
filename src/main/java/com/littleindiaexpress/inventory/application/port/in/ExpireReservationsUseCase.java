package com.littleindiaexpress.inventory.application.port.in;

public interface ExpireReservationsUseCase {

    /** Releases active holds whose expiry time has passed and returns how many were expired. */
    int expireDue(int limit);
}
