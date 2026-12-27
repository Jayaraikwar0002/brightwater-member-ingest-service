package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class SourceRecord {
    @Id
    private UUID id;
    private UUID tenantId;
    private String source;
    private String recordType;
    private String sourceMemberId;
    private OffsetDateTime eventTime;
    private String fingerprint;
    @JdbcTypeCode(SqlTypes.JSON) private JsonNode payload;
    private String status;
    private String quarantineReason;
    private OffsetDateTime receivedAt = OffsetDateTime.now();
}