package com.littleindiaexpress.inventory.domain.model;

import java.util.EnumSet;
import java.util.Set;

public enum ReservationStatus {
    /** Temporary hold that the expiry job releases once it passes its expiry time. */
    ACTIVE,
    /** Held for a placed order. It never expires and is released only on cancellation. */
    COMMITTED,
    /** Stock left the shelf when delivery completed. */
    CONSUMED,
    RELEASED,
    EXPIRED;

    public static final Set<ReservationStatus> HELD = EnumSet.of(ACTIVE, COMMITTED);

    public boolean isHeld() {
        return HELD.contains(this);
    }
}
