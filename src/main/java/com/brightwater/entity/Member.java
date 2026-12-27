package com.brightwater.entity;



import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.Id;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Member {
    @Id private UUID id;
    private UUID tenantId;
    private String firstName;
    private String lastName;
    private String sex;
    private Integer birthYear;
    private String phone;
    private String preferredLanguage;
    private String riskLevel;
    private String careManager;
    private String enrollmentStatus;
    private OffsetDateTime lastContactAt;
    private String lastContactOutcome;
    private boolean doNotContact = true;
    private boolean deceased;
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
