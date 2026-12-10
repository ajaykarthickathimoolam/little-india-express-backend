package com.littleindiaexpress.inventory.application.port.out;

import com.littleindiaexpress.inventory.domain.model.InventoryMovement;

public interface MovementRepository {

    void save(InventoryMovement movement);
}
