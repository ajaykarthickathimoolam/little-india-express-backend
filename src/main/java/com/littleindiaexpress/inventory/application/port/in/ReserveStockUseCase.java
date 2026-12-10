package com.littleindiaexpress.inventory.application.port.in;

import com.littleindiaexpress.inventory.application.command.ReserveStockCommand;
import com.littleindiaexpress.inventory.application.dto.ReservationResponse;

public interface ReserveStockUseCase {

    ReservationResponse reserve(ReserveStockCommand command);
}
