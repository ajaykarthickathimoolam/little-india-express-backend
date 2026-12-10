package com.littleindiaexpress.payment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "payment", name = "cod_policies")
public class CodPolicyEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(name = "max_order_minor", nullable = false)
    private long maxOrderMinor;

    @Column(name = "allowed_regions", nullable = false, length = 512)
    private String allowedRegions;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private boolean active;

    protected CodPolicyEntity() {
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public long getMaxOrderMinor() {
        return maxOrderMinor;
    }

    public String getAllowedRegions() {
        return allowedRegions;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isActive() {
        return active;
    }
}
