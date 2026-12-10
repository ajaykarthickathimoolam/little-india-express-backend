package com.littleindiaexpress.customer.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface FindCustomerContactUseCase {

    Optional<CustomerContact> findByCustomerId(UUID customerId);
}
