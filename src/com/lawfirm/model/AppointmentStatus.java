package com.lawfirm.model;

public enum AppointmentStatus {
    SCHEDULED("Scheduled"), RESCHEDULED("Rescheduled"), COMPLETED("Completed"), CANCELLED("Cancelled");

    private final String label;
    AppointmentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
