package com.lawfirm.model;

import com.lawfirm.util.Validator;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a registered law firm. Each firm has an admin, lawyers, and clients.
 */
public class LawFirm extends Entity implements Searchable {
    private static final long serialVersionUID = 1L;

    private String name;
    private String address;
    private String phone;
    private String email;
    private String specialization;
    private String adminUserId;  // The firm admin user ID
    private boolean active = true;

    // Pending lawyer registration requests (user IDs)
    private final List<String> pendingLawyerIds = new ArrayList<>();
    // Approved lawyers
    private final List<String> approvedLawyerIds = new ArrayList<>();

    public LawFirm(String id, String name, String address, String phone, String email,
                   String specialization, String adminUserId) {
        super(id);
        this.name = Validator.required(name, "Firm name", 2, 200);
        this.address = Validator.optional(address, "Address", 400);
        this.phone = phone;
        this.email = email;
        this.specialization = Validator.optional(specialization, "Specialization", 300);
        this.adminUserId = adminUserId;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = Validator.required(name, "Firm name", 2, 200); touch(); }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; touch(); }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; touch(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; touch(); }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; touch(); }
    public String getAdminUserId() { return adminUserId; }
    public void setAdminUserId(String adminUserId) { this.adminUserId = adminUserId; touch(); }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; touch(); }

    public List<String> getPendingLawyerIds() { return pendingLawyerIds; }
    public List<String> getApprovedLawyerIds() { return approvedLawyerIds; }

    public void addPendingLawyer(String userId) {
        if (!pendingLawyerIds.contains(userId)) { pendingLawyerIds.add(userId); touch(); }
    }
    public void removePendingLawyer(String userId) { pendingLawyerIds.remove(userId); touch(); }
    public void addApprovedLawyer(String userId) {
        if (!approvedLawyerIds.contains(userId)) { approvedLawyerIds.add(userId); touch(); }
    }
    public void removeApprovedLawyer(String userId) { approvedLawyerIds.remove(userId); touch(); }

    @Override
    public boolean matches(String q) {
        return Searchable.contains(name, q) || Searchable.contains(email, q)
                || Searchable.contains(specialization, q) || Searchable.contains(getId(), q);
    }
}
