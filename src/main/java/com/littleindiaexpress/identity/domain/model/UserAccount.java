package com.littleindiaexpress.identity.domain.model;

import java.util.UUID;

public record UserAccount(UUID id, String email, String passwordHash) {

    public static UserAccount register(UUID id, EmailAddress email, String passwordHash) {
        return new UserAccount(id, email.value(), passwordHash);
    }
}
