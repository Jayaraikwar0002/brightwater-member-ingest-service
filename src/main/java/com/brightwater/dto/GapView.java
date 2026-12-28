package com.brightwater.dto;

import java.time.LocalDate;

public class GapView {
    private final String measure;
    private final int measureYear;
    private final String status;
    private final LocalDate closedOn;
    private final boolean contactable;

    public GapView(String measure, int measureYear, String status,
                   LocalDate closedOn, boolean contactable) {
        this.measure = measure;
        this.measureYear = measureYear;
        this.status = status;
        this.closedOn = closedOn;
        this.contactable = contactable;
    }

    public String getMeasure() { return measure; }
    public int getMeasureYear() { return measureYear; }
    public String getStatus() { return status; }
    public LocalDate getClosedOn() { return closedOn; }
    public boolean isContactable() { return contactable; }
}