package com.lawfirm.model;

public enum AppointmentType {
    CONSULTATION("Client consultation"), HEARING("Court hearing"), FOLLOW_UP("Follow-up"), OTHER("Other");

    private final String label;
    AppointmentType(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
