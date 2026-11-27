package com.lawfirm.model;

/** Administrator account — has the highest privileges within a firm (or globally if superAdmin). */
public class Administrator extends User {
    private static final long serialVersionUID = 1L;
    private boolean superAdmin = false;

    public Administrator(String id, String fullName, String email, String passwordHash) {
        super(id, fullName, email, passwordHash);
    }

    @Override public Role getRole() { return superAdmin ? Role.SUPER_ADMIN : Role.FIRM_ADMIN; }
    @Override public boolean canArchive() { return true; }
    @Override public boolean canDeleteRecords() { return true; }
    @Override public boolean canManageUsers() { return true; }

    public boolean isSuperAdmin() { return superAdmin; }
    public void setSuperAdmin(boolean superAdmin) { this.superAdmin = superAdmin; }
}
