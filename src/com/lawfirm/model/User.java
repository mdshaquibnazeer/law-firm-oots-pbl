package com.lawfirm.model;

import com.lawfirm.util.Validator;

/**
 * Abstract account. Each role is a subclass that overrides the permission methods,
 * so callers ask "can this user archive?" without checking the role themselves (polymorphism).
 */
public abstract class User extends Entity implements Searchable {
    private static final long serialVersionUID = 1L;

    private String fullName;
    private final String email;
    private String passwordHash;
    private boolean active = true;
    private String firmId;              // null for SUPER_ADMIN
    private boolean approved = true;    // lawyers need approval from firm admin

    protected User(String id, String fullName, String email, String passwordHash) {
        super(id);
        this.fullName = Validator.required(fullName, "Name", 2, 120);
        this.email = Validator.requiredEmail(email);
        this.passwordHash = passwordHash;
    }

    public abstract Role getRole();
    public abstract boolean canArchive();
    public abstract boolean canDeleteRecords();
    public boolean canManageUsers() { return false; }

    public static User create(Role role, String id, String fullName, String email, String passwordHash) {
        switch (role) {
            case SUPER_ADMIN: {
                Administrator a = new Administrator(id, fullName, email, passwordHash);
                a.setSuperAdmin(true);
                return a;
            }
            case FIRM_ADMIN: return new Administrator(id, fullName, email, passwordHash);
            case ADMINISTRATOR: return new Administrator(id, fullName, email, passwordHash);
            case LAWYER: return new Lawyer(id, fullName, email, passwordHash);
            case CLIENT: return new ClientUser(id, fullName, email, passwordHash);
            default: return new Staff(id, fullName, email, passwordHash);
        }
    }

    /** True for accounts that may be assigned to cases and appointments. */
    public boolean isAssignable() { return active && approved && (getRole() == Role.LAWYER || getRole() == Role.ADMINISTRATOR || getRole() == Role.FIRM_ADMIN); }

    public String getFullName() { return fullName; }
    public void setFullName(String name) { this.fullName = Validator.required(name, "Name", 2, 120); touch(); }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String hash) { this.passwordHash = hash; touch(); }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; touch(); }
    public String getFirmId() { return firmId; }
    public void setFirmId(String firmId) { this.firmId = firmId; touch(); }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; touch(); }

    @Override public boolean matches(String q) { return Searchable.contains(fullName, q) || Searchable.contains(email, q); }
}
