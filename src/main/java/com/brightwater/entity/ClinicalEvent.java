package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
public class ClinicalEvent {
    @Id
    private UUID id;
    private UUID tenantId;
    private String source;
    private String sourceMemberId;
    private String code;
    private LocalDate serviceDate;
    private LocalDate receivedDate;
    private String note;
}