package com.brightwater.dto;


import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class MemberView {
    private final UUID id;
    private final List<String> sourceMemberIds;
    private final String firstName;
    private final String lastName;
    private final Integer birthYear;
    private final String phone;
    private final String preferredLanguage;
    private final String riskLevel;
    private final String careManager;
    private final String enrollmentStatus;
    private final boolean doNotContact;
    private final boolean deceased;
    private final OffsetDateTime lastContactAt;
    private final String lastContactOutcome;
    private final List<GapView> gaps;

    public MemberView(UUID id, List<String> sourceMemberIds, String firstName, String lastName,
                      Integer birthYear, String phone, String preferredLanguage, String riskLevel,
                      String careManager, String enrollmentStatus, boolean doNotContact,
                      boolean deceased, OffsetDateTime lastContactAt, String lastContactOutcome,
                      List<GapView> gaps) {
        this.id = id;
        this.sourceMemberIds = sourceMemberIds;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthYear = birthYear;
        this.phone = phone;
        this.preferredLanguage = preferredLanguage;
        this.riskLevel = riskLevel;
        this.careManager = careManager;
        this.enrollmentStatus = enrollmentStatus;
        this.doNotContact = doNotContact;
        this.deceased = deceased;
        this.lastContactAt = lastContactAt;
        this.lastContactOutcome = lastContactOutcome;
        this.gaps = gaps;
    }

    public UUID getId() {
        return id;
    }

    public List<String> getSourceMemberIds() {
        return sourceMemberIds;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public String getPhone() {
        return phone;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public String getCareManager() {
        return careManager;
    }

    public String getEnrollmentStatus() {
        return enrollmentStatus;
    }

    public boolean isDoNotContact() {
        return doNotContact;
    }

    public boolean isDeceased() {
        return deceased;
    }

    public OffsetDateTime getLastContactAt() {
        return lastContactAt;
    }

    public String getLastContactOutcome() {
        return lastContactOutcome;
    }

    public List<GapView> getGaps() {
        return gaps;
    }
}