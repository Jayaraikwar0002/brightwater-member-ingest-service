package com.brightwater.dto;


import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class WorklistItem {
    private final UUID id;
    private final String firstName, lastName, phone, preferredLanguage, riskLevel;
    private final Instant lastContactAt;
    private final List<String> openGaps;

    public WorklistItem(UUID id, String firstName, String lastName, String phone,
                        String preferredLanguage, String riskLevel,
                        Instant lastContactAt, List<String> openGaps) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.preferredLanguage = preferredLanguage;
        this.riskLevel = riskLevel;
        this.lastContactAt = lastContactAt;
        this.openGaps = openGaps;
    }

    public UUID getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getPhone() { return phone; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public String getRiskLevel() { return riskLevel; }
    public Instant getLastContactAt() { return lastContactAt; }
    public List<String> getOpenGaps() { return openGaps; }
}