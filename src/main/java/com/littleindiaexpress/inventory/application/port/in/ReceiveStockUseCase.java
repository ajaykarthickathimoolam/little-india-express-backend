package com.littleindiaexpress.inventory.application.port.in;

import com.littleindiaexpress.inventory.application.command.ReceiveStockCommand;
import com.littleindiaexpress.inventory.application.dto.StockAvailabilityResponse;

public interface ReceiveStockUseCase {

    StockAvailabilityResponse receive(ReceiveStockCommand command);
}
