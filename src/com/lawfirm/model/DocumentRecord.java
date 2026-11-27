package com.lawfirm.model;

import com.lawfirm.util.Validator;

/** Metadata for a stored file. The file itself lives in the private vault under a random name. */
public class DocumentRecord extends Entity implements Searchable {
    private static final long serialVersionUID = 1L;

    private final String clientId;
    private final String caseId;
    private final String title;
    private final DocumentCategory category;
    private final String description;
    private final String originalFileName;
    private final String storedFileName;
    private final long sizeBytes;
    private final String uploadedBy;

    public DocumentRecord(String id, String clientId, String caseId, String title, DocumentCategory category, String description,
                          String originalFileName, String storedFileName, long sizeBytes, String uploadedBy) {
        super(id);
        this.clientId = clientId; this.caseId = caseId;
        this.title = Validator.required(title, "Title", 2, 200);
        this.category = category == null ? DocumentCategory.OTHER : category;
        this.description = Validator.optional(description, "Description", 2000);
        this.originalFileName = originalFileName; this.storedFileName = storedFileName;
        this.sizeBytes = sizeBytes; this.uploadedBy = uploadedBy;
    }

    @Override public boolean matches(String q) { return Searchable.contains(title, q) || Searchable.contains(originalFileName, q); }

    public String getClientId() { return clientId; }
    public String getCaseId() { return caseId; }
    public String getTitle() { return title; }
    public DocumentCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public String getOriginalFileName() { return originalFileName; }
    public String getStoredFileName() { return storedFileName; }
    public long getSizeBytes() { return sizeBytes; }
    public String getUploadedBy() { return uploadedBy; }
}
