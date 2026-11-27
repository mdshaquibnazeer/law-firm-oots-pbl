package com.lawfirm.model;

/**
 * Represents a client as a user (login account).
 * Different from the Client entity which is a legal client record.
 * This class is named as an inner part of the User hierarchy but mapped to Role.CLIENT.
 */
public class ClientUser extends User {
    private static final long serialVersionUID = 1L;

    public ClientUser(String id, String fullName, String email, String passwordHash) {
        super(id, fullName, email, passwordHash);
    }

    @Override public Role getRole() { return Role.CLIENT; }
    @Override public boolean canArchive() { return false; }
    @Override public boolean canDeleteRecords() { return false; }
}
