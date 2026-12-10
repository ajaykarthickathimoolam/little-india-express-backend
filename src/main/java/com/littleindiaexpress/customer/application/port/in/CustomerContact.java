package com.littleindiaexpress.customer.application.port.in;

import java.util.UUID;

public record CustomerContact(UUID customerId, String fullName, String email, String phone) {
}
