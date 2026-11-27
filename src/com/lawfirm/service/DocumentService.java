package com.lawfirm.service;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** Documents are copied into a private vault folder under random names; records hold only metadata. */
public class DocumentService extends BaseService {
    public static final long MAX_BYTES = 10L * 1024 * 1024;
    public static final Set<String> ALLOWED = Set.of("pdf", "png", "jpg", "jpeg", "doc", "docx", "txt");

    public DocumentService(DataStore store, Session session) { super(store, session); }

    public DocumentRecord upload(Path source, String clientId, String caseId, String title, DocumentCategory category, String description)
            throws IOException {
        User me = currentUser();
        Client client = store.clients.get(clientId);
        if (client.isArchived()) throw new ValidationException("Documents cannot be added to an archived client.");
        if (caseId != null && !store.cases.get(caseId).getClientId().equals(client.getId()))
            throw new ValidationException("That case does not belong to this client.");
        if (source == null || !Files.isRegularFile(source)) throw new ValidationException("The file could not be found.");
        String name = source.getFileName().toString();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED.contains(ext)) throw new ValidationException("This file type is not allowed. Use PDF, PNG, JPG, DOC, DOCX or TXT.");
        long size = Files.size(source);
        if (size == 0) throw new ValidationException("The file is empty.");
        if (size > MAX_BYTES) throw new ValidationException("The file is larger than " + MAX_BYTES / 1024 / 1024 + " MB.");

        String stored = UUID.randomUUID() + "." + ext;
        DocumentRecord record = new DocumentRecord(store.documents.nextId(), client.getId(), caseId, title, category, description,
                name, stored, size, me.getId()); // validates title before any file is copied
        Files.copy(source, store.getVault().resolve(stored));
        store.documents.save(record);
        commit();
        return record;
    }

    /** Copies a stored file to a folder chosen by the user. */
    public Path export(String id, Path targetDir) throws IOException {
        currentUser();
        DocumentRecord d = store.documents.get(id);
        Files.createDirectories(targetDir);
        Path target = targetDir.resolve(d.getOriginalFileName());
        for (int i = 1; Files.exists(target); i++) target = targetDir.resolve(i + "_" + d.getOriginalFileName());
        return Files.copy(store.getVault().resolve(d.getStoredFileName()), target);
    }

    public void delete(String id) throws IOException {
        requireDelete();
        DocumentRecord d = store.documents.get(id);
        store.documents.remove(d.getId());
        Files.deleteIfExists(store.getVault().resolve(d.getStoredFileName()));
        commit();
    }

    public List<DocumentRecord> search(String query, DocumentCategory category, String clientId, String caseId) {
        currentUser();
        return store.documents.filter(d ->
                (category == null || d.getCategory() == category) && (clientId == null || d.getClientId().equals(clientId))
                && (caseId == null || caseId.equals(d.getCaseId())) && (query == null || query.isBlank() || d.matches(query.trim())))
            .stream().sorted(Comparator.comparing(DocumentRecord::getCreatedAt).reversed()).collect(Collectors.toList());
    }
}
