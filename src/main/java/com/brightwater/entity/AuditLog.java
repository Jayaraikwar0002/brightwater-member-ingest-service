package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID tenantId;
    private String actor;
    private String action;
    private UUID memberId;
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public AuditLog(UUID tenantId, String actor, String action, UUID memberId) {
        this.tenantId = tenantId;
        this.actor = actor;
        this.action = action;
        this.memberId = memberId;
    }
}

