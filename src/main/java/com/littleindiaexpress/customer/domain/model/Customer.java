package com.littleindiaexpress.customer.domain.model;

import com.littleindiaexpress.customer.domain.exception.InvalidCustomerStateException;

import java.time.Instant;
import java.util.UUID;

public record Customer(
        UUID id,
        UUID userId,
        String fullName,
        String email,
        String phone,
        Instant createdAt,
        Instant updatedAt
) {

    public Customer {
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidCustomerStateException("Name is required");
        }
        if (email == null || email.isBlank()) {
            throw new InvalidCustomerStateException("Email is required");
        }
    }

    public static Customer register(UUID id, UUID userId, String fullName, String email, String phone, Instant now) {
        return new Customer(id, userId, fullName.trim(), email, normalizePhone(phone), now, now);
    }

    public Customer withContact(String newName, String newPhone, Instant updatedAt) {
        return new Customer(id, userId, newName.trim(), email, normalizePhone(newPhone), createdAt, updatedAt);
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}
