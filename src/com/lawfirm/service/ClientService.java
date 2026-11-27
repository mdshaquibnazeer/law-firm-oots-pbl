package com.lawfirm.service;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ClientService extends BaseService {
    public enum Scope { ACTIVE, ARCHIVED, ALL }

    public ClientService(DataStore store, Session session) { super(store, session); }

    public Client create(String name, ClientType type, String phone, String email, String address, String notes) {
        currentUser();
        Client c = new Client(store.clients.nextId(), name, type, phone, email, address, notes);
        rejectDuplicatePhone(c.getPhone(), null);
        store.clients.save(c);
        commit();
        return c;
    }

    public void update(String id, String name, ClientType type, String phone, String email, String address, String notes) {
        currentUser();
        Client c = store.clients.get(id);
        if (c.isArchived()) throw new ValidationException("Restore the client before editing.");
        rejectDuplicatePhone(phone == null ? "" : phone.trim(), id);
        c.update(name, type, phone, email, address, notes);
        commit();
    }

    public void archive(String id) { requireArchive(); store.clients.get(id).archive(); commit(); }
    public void restore(String id) { requireArchive(); store.clients.get(id).restore(); commit(); }
    public Client get(String id) { currentUser(); return store.clients.get(id); }

    public List<Client> search(String query, ClientType type, Scope scope, Comparator<Client> order) {
        currentUser();
        return store.clients.filter(c ->
                (scope == Scope.ALL || (scope == Scope.ACTIVE) != c.isArchived())
                && (type == null || c.getType() == type)
                && (query == null || query.isBlank() || c.matches(query.trim())))
            .stream().sorted(order == null ? Comparator.comparing(Client::getFullName, String.CASE_INSENSITIVE_ORDER) : order)
            .collect(Collectors.toList());
    }

    private void rejectDuplicatePhone(String phone, String exceptId) {
        boolean dup = !store.clients.filter(c -> c.getPhone().equals(phone) && !c.getId().equals(exceptId)).isEmpty();
        if (dup) throw new ValidationException("Another client already uses this phone number.");
    }
}
