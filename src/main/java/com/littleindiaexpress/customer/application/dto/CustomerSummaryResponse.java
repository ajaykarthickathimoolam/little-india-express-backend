package com.littleindiaexpress.customer.application.dto;

import java.util.UUID;

public record CustomerSummaryResponse(UUID customerId, String fullName, String email, String phone) {
}
