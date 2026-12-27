package com.brightwater.entity;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.Id;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class MatchReview {
    @Id
    private UUID id;
    private UUID tenantId;
    private UUID sourceRecordId;
    private UUID candidateMemberId;
    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode evidence;
    private String status = "PENDING";
    private String reviewedBy;
    private OffsetDateTime reviewedAt;
}
