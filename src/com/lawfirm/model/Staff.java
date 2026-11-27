package com.lawfirm.model;

/** Assists with records but cannot archive or delete. */
public class Staff extends User {
    private static final long serialVersionUID = 1L;
    public Staff(String id, String name, String email, String hash) { super(id, name, email, hash); }
    @Override public Role getRole() { return Role.STAFF; }
    @Override public boolean canArchive() { return false; }
    @Override public boolean canDeleteRecords() { return false; }
}
