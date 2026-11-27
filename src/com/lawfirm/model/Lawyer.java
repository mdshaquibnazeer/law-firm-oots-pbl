package com.lawfirm.model;

/** Manages clients, cases, appointments and documents, including archiving. */
public class Lawyer extends User {
    private static final long serialVersionUID = 1L;
    public Lawyer(String id, String name, String email, String hash) { super(id, name, email, hash); }
    @Override public Role getRole() { return Role.LAWYER; }
    @Override public boolean canArchive() { return true; }
    @Override public boolean canDeleteRecords() { return true; }
}
