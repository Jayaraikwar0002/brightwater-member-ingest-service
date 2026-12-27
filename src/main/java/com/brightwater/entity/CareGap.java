package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@IdClass(CareGapId.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CareGap {
    @Id
    private UUID tenantId;
    @Id
    private UUID memberId;
    @Id
    private String measure;
    @Id
    private int measureYear;
    private String status;
    private LocalDate closedOn;
    private String preferredLanguage;
    private boolean contactable;
}