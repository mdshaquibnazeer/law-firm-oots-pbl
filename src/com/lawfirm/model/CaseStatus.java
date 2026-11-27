package com.lawfirm.model;

public enum CaseStatus {
    OPEN("Open"), IN_PROGRESS("In progress"), PENDING("Pending"), CLOSED("Closed"), ARCHIVED("Archived");

    private final String label;
    CaseStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
