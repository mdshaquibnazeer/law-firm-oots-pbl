package com.lawfirm.model;

import com.lawfirm.util.Validator;
import java.time.LocalDateTime;

/** A person or business the practice represents. Fields are private and changed only through validating methods. */
public class Client extends Entity implements Searchable, Archivable {
    private static final long serialVersionUID = 1L;

    private String fullName;
    private ClientType type;
    private String phone;
    private String email;
    private String address;
    private String notes;
    private LocalDateTime archivedAt;

    public Client(String id, String fullName, ClientType type, String phone, String email, String address, String notes) {
        super(id);
        update(fullName, type, phone, email, address, notes);
        this.archivedAt = null;
    }

    public final void update(String fullName, ClientType type, String phone, String email, String address, String notes) {
        String n = Validator.required(fullName, "Name", 2, 120);
        String p = Validator.phone(phone);
        String e = Validator.email(email);
        String a = Validator.optional(address, "Address", 400);
        String no = Validator.optional(notes, "Notes", 4000);
        this.fullName = n; this.type = type == null ? ClientType.INDIVIDUAL : type;
        this.phone = p; this.email = e; this.address = a; this.notes = no;
        touch();
    }

    @Override public void archive() { archivedAt = LocalDateTime.now(); touch(); }
    @Override public void restore() { archivedAt = null; touch(); }
    @Override public boolean isArchived() { return archivedAt != null; }

    @Override public boolean matches(String q) {
        return Searchable.contains(fullName, q) || Searchable.contains(phone, q) || Searchable.contains(email, q) || Searchable.contains(getId(), q);
    }

    public String getFullName() { return fullName; }
    public ClientType getType() { return type; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getNotes() { return notes; }
}
