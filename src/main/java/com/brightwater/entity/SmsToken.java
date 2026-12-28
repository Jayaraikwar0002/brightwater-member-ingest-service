package com.brightwater.entity;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.Instant;
import java.util.UUID;

@Entity
public class SmsToken {
    @Id
    private UUID token;
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;
    @Column(name = "member_id", nullable = false)
    private UUID memberId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SmsToken() {
    }

    public SmsToken(UUID tenantId, UUID memberId) {
        this.token = UUID.randomUUID();
        this.tenantId = tenantId;
        this.memberId = memberId;
        this.createdAt = Instant.now();
    }

    public UUID getToken() {
        return token;
    }
}