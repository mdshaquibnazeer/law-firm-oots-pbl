package com.lawfirm.model;

public enum DocumentCategory {
    FILING("Case filing"), COURT_ORDER("Court order"), EVIDENCE("Evidence"), AGREEMENT("Agreement"), IDENTIFICATION("Identification"), OTHER("Other");

    private final String label;
    DocumentCategory(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
