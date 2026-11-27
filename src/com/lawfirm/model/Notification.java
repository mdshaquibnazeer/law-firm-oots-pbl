package com.lawfirm.model;

import java.time.LocalDateTime;

/**
 * Notification for firm admins about lawyer registrations, appointments, etc.
 */
public class Notification extends Entity implements Searchable {
    private static final long serialVersionUID = 1L;

    public enum NotifType { LAWYER_REGISTRATION, APPOINTMENT_REQUEST, CASE_ASSIGNED, GENERAL }

    private final String targetUserId;   // who receives this notification
    private final String fromUserId;     // who triggered it (may be null)
    private final NotifType type;
    private final String message;
    private final String referenceId;    // optional: ID of related entity
    private boolean read = false;

    public Notification(String id, String targetUserId, String fromUserId, NotifType type,
                        String message, String referenceId) {
        super(id);
        this.targetUserId = targetUserId;
        this.fromUserId = fromUserId;
        this.type = type;
        this.message = message;
        this.referenceId = referenceId;
    }

    public String getTargetUserId() { return targetUserId; }
    public String getFromUserId() { return fromUserId; }
    public NotifType getType() { return type; }
    public String getMessage() { return message; }
    public String getReferenceId() { return referenceId; }
    public boolean isRead() { return read; }
    public void markRead() { this.read = true; touch(); }

    @Override
    public boolean matches(String q) {
        return Searchable.contains(message, q);
    }
}
