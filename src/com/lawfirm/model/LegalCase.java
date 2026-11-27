package com.lawfirm.model;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.util.Validator;
import java.time.LocalDate;

/** A legal matter. It always belongs to exactly one client, which cannot change after creation. */
public class LegalCase extends Entity implements Searchable, Archivable {
    private static final long serialVersionUID = 1L;

    private final String clientId;
    private String title;
    private String referenceNumber;
    private String caseType;
    private String court;
    private String description;
    private CaseStatus status = CaseStatus.OPEN;
    private String assignedLawyerId;
    private LocalDate filingDate;
    private LocalDate nextHearingDate;

    public LegalCase(String id, String clientId, String title, String referenceNumber, String caseType, String court,
                     String description, String assignedLawyerId, LocalDate filingDate, LocalDate nextHearingDate) {
        super(id);
        if (clientId == null || clientId.isBlank()) throw new ValidationException("A case must be linked to a client.");
        this.clientId = clientId;
        update(title, referenceNumber, caseType, court, description, assignedLawyerId, filingDate, nextHearingDate);
    }

    public final void update(String title, String referenceNumber, String caseType, String court, String description,
                             String assignedLawyerId, LocalDate filingDate, LocalDate nextHearingDate) {
        String t = Validator.required(title, "Title", 2, 200);
        String ref = Validator.optional(referenceNumber, "Reference number", 80);
        String type = Validator.required(caseType == null ? "Other" : caseType, "Case type", 2, 60);
        String c = Validator.optional(court, "Court", 200);
        String d = Validator.optional(description, "Description", 8000);
        if (filingDate != null && nextHearingDate != null && nextHearingDate.isBefore(filingDate))
            throw new ValidationException("The hearing cannot be before the filing date.");
        this.title = t; this.referenceNumber = ref; this.caseType = type; this.court = c; this.description = d;
        this.assignedLawyerId = assignedLawyerId; this.filingDate = filingDate; this.nextHearingDate = nextHearingDate;
        touch();
    }

    public void setStatus(CaseStatus status) { this.status = status; touch(); }
    @Override public void archive() { setStatus(CaseStatus.ARCHIVED); }
    @Override public void restore() { setStatus(CaseStatus.OPEN); }
    @Override public boolean isArchived() { return status == CaseStatus.ARCHIVED; }

    @Override public boolean matches(String q) {
        return Searchable.contains(title, q) || Searchable.contains(referenceNumber, q) || Searchable.contains(getId(), q);
    }

    public String getClientId() { return clientId; }
    public String getTitle() { return title; }
    public String getReferenceNumber() { return referenceNumber; }
    public String getCaseType() { return caseType; }
    public String getCourt() { return court; }
    public String getDescription() { return description; }
    public CaseStatus getStatus() { return status; }
    public String getAssignedLawyerId() { return assignedLawyerId; }
    public LocalDate getFilingDate() { return filingDate; }
    public LocalDate getNextHearingDate() { return nextHearingDate; }
}
