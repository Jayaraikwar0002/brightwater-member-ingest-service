package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "care_outcome")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CareOutcome {
    @Id
    private UUID id;
    private UUID tenantId;
    private UUID memberId;
    private String outcome;
    private String recordedBy;
    private Instant createdAt;
}
