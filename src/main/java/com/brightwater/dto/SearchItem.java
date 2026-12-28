package com.brightwater.dto;


import java.util.UUID;

public class SearchItem {
    private final UUID id;
    private final String firstName, lastName, careManager, preferredLanguage;

    public SearchItem(UUID id, String firstName, String lastName,
                      String careManager, String preferredLanguage) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.careManager = careManager;
        this.preferredLanguage = preferredLanguage;
    }

    public UUID getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getCareManager() { return careManager; }
    public String getPreferredLanguage() { return preferredLanguage; }
}