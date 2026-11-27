package com.lawfirm.model;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.util.Validator;
import java.time.LocalDateTime;

/** A consultation, hearing or follow-up for a client, optionally tied to one of that client's cases. */
public class Appointment extends Entity implements Searchable {
    private static final long serialVersionUID = 1L;

    private final String clientId;
    private String caseId;
    private String lawyerId;
    private String title;
    private AppointmentType type;
    private LocalDateTime start;
    private LocalDateTime end;
    private String location;
    private String notes;
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    public Appointment(String id, String clientId, String caseId, String lawyerId, String title, AppointmentType type,
                       LocalDateTime start, LocalDateTime end, String location, String notes) {
        super(id);
        if (clientId == null || clientId.isBlank()) throw new ValidationException("An appointment must be linked to a client.");
        this.clientId = clientId;
        update(caseId, lawyerId, title, type, start, end, location, notes);
    }

    public final void update(String caseId, String lawyerId, String title, AppointmentType type,
                             LocalDateTime start, LocalDateTime end, String location, String notes) {
        String t = Validator.required(title, "Title", 2, 200);
        if (start == null || end == null) throw new ValidationException("Start and end times are required.");
        if (!end.isAfter(start)) throw new ValidationException("The end time must be after the start time.");
        String loc = Validator.optional(location, "Location", 300);
        String n = Validator.optional(notes, "Notes", 4000);
        this.caseId = caseId; this.lawyerId = lawyerId; this.title = t;
        this.type = type == null ? AppointmentType.OTHER : type;
        this.start = start; this.end = end; this.location = loc; this.notes = n;
        touch();
    }

    public boolean isActive() { return status == AppointmentStatus.SCHEDULED || status == AppointmentStatus.RESCHEDULED; }
    public boolean overlaps(LocalDateTime from, LocalDateTime to) { return start.isBefore(to) && end.isAfter(from); }
    public void setStatus(AppointmentStatus status) { this.status = status; touch(); }

    @Override public boolean matches(String q) { return Searchable.contains(title, q) || Searchable.contains(location, q); }

    public String getClientId() { return clientId; }
    public String getCaseId() { return caseId; }
    public String getLawyerId() { return lawyerId; }
    public String getTitle() { return title; }
    public AppointmentType getType() { return type; }
    public LocalDateTime getStart() { return start; }
    public LocalDateTime getEnd() { return end; }
    public String getLocation() { return location; }
    public String getNotes() { return notes; }
    public AppointmentStatus getStatus() { return status; }
}
