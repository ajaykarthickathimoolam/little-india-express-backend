package com.littleindiaexpress.inventory.domain.model;

import java.util.UUID;

public record MovementId(UUID value) {

    public MovementId {
        if (value == null) {
            throw new IllegalArgumentException("Movement id is required");
        }
    }
}
