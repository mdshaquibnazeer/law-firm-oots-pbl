package com.lawfirm.model;

public enum ClientType {
    INDIVIDUAL("Individual"), BUSINESS("Business");

    private final String label;
    ClientType(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
