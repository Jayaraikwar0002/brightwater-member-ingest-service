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
@Table(name = "ingest_run")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class IngestRun {
    @Id
    private UUID id;
    private UUID tenantId;
    private String recordType;
    private int received;
    private int rejected;
    private Instant createdAt;
}
