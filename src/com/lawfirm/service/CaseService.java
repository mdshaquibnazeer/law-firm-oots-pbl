package com.lawfirm.service;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class CaseService extends BaseService {
    public CaseService(DataStore store, Session session) { super(store, session); }

    public LegalCase create(String clientId, String title, String reference, String caseType, String court, String description,
                            String lawyerId, LocalDate filing, LocalDate hearing) {
        currentUser();
        Client client = store.clients.get(clientId);
        if (client.isArchived()) throw new ValidationException("Cases cannot be added to an archived client.");
        checkLawyer(lawyerId);
        checkReference(reference, null);
        LegalCase c = new LegalCase(store.cases.nextId(), client.getId(), title, reference, caseType, court, description, lawyerId, filing, hearing);
        store.cases.save(c);
        commit();
        return c;
    }

    public void update(String id, String title, String reference, String caseType, String court, String description,
                       String lawyerId, LocalDate filing, LocalDate hearing) {
        currentUser();
        LegalCase c = store.cases.get(id);
        if (c.isArchived()) throw new ValidationException("Reopen the case before editing.");
        checkLawyer(lawyerId);
        checkReference(reference, id);
        c.update(title, reference, caseType, court, description, lawyerId, filing, hearing);
        commit();
    }

    public void setStatus(String id, CaseStatus status) {
        if (status == CaseStatus.ARCHIVED || store.cases.get(id).isArchived()) requireArchive(); else currentUser();
        store.cases.get(id).setStatus(status);
        commit();
    }

    public LegalCase get(String id) { currentUser(); return store.cases.get(id); }

    public List<LegalCase> forClient(String clientId) {
        currentUser();
        return store.cases.filter(c -> c.getClientId().equals(clientId)).stream()
            .sorted(Comparator.comparing(LegalCase::getUpdatedAt).reversed()).collect(Collectors.toList());
    }

    /** Archived cases are hidden unless that status is chosen explicitly. */
    public List<LegalCase> search(String query, CaseStatus status, String lawyerId, Comparator<LegalCase> order) {
        currentUser();
        return store.cases.filter(c ->
                (status != null ? c.getStatus() == status : !c.isArchived())
                && (lawyerId == null || lawyerId.equals(c.getAssignedLawyerId()))
                && (query == null || query.isBlank() || c.matches(query.trim())))
            .stream().sorted(order == null ? Comparator.comparing(LegalCase::getUpdatedAt).reversed() : order)
            .collect(Collectors.toList());
    }

    private void checkLawyer(String lawyerId) {
        if (lawyerId != null && !store.users.get(lawyerId).isAssignable()) throw new ValidationException("Choose an active lawyer.");
    }
    private void checkReference(String reference, String exceptId) {
        if (reference == null || reference.isBlank()) return;
        String r = reference.trim();
        if (!store.cases.filter(c -> r.equalsIgnoreCase(c.getReferenceNumber()) && !c.getId().equals(exceptId)).isEmpty())
            throw new ValidationException("Another case already uses this reference number.");
    }
}
