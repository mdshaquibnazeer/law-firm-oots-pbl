package com.lawfirm.service;

import com.lawfirm.exception.PermissionDeniedException;
import com.lawfirm.model.User;
import com.lawfirm.store.DataStore;

/** Shared behaviour for all services: access to data and the permission checks (abstraction + inheritance). */
public abstract class BaseService {
    protected final DataStore store;
    protected final Session session;

    protected BaseService(DataStore store, Session session) { this.store = store; this.session = session; }

    protected User currentUser() {
        if (!session.isSignedIn()) throw new PermissionDeniedException("use the system without signing in");
        return session.getUser();
    }
    protected void requireArchive() { if (!currentUser().canArchive()) throw new PermissionDeniedException("archive records"); }
    protected void requireDelete() { if (!currentUser().canDeleteRecords()) throw new PermissionDeniedException("delete records"); }
    protected void requireAdmin() { if (!currentUser().canManageUsers()) throw new PermissionDeniedException("manage users"); }
    protected void commit() { store.save(); }
}
