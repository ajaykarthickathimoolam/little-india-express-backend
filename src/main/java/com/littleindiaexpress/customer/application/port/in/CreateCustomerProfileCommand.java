package com.littleindiaexpress.customer.application.port.in;

import java.util.UUID;

public record CreateCustomerProfileCommand(UUID userId, String fullName, String email, String phone) {
}
