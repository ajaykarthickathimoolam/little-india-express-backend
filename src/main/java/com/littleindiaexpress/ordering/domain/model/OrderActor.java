package com.littleindiaexpress.ordering.domain.model;

import java.util.UUID;

public record OrderActor(UUID userId, boolean staff) {

    public static OrderActor customer(UUID userId) {
        return new OrderActor(userId, false);
    }

    public static OrderActor staff(UUID userId) {
        return new OrderActor(userId, true);
    }
}
