package com.littleindiaexpress.identity.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "identity", name = "roles")
public class RoleEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 64)
    private String name;

    protected RoleEntity() {
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
