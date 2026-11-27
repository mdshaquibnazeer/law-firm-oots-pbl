package com.lawfirm.model;

public enum Role {
    SUPER_ADMIN("Super Admin"),
    FIRM_ADMIN("Firm Admin"),
    ADMINISTRATOR("Administrator"),
    LAWYER("Lawyer"),
    CLIENT("Client"),
    STAFF("Staff");

    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
