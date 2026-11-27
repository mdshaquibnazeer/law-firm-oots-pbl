package com.lawfirm.ui;

import com.lawfirm.service.*;
import com.lawfirm.store.DataStore;

/** Wires the store, session and services together once at start-up. */
public class AppContext {
    public final DataStore store;
    public final Session session;
    public final AuthService auth;
    public final UserService users;
    public final ClientService clients;
    public final CaseService cases;
    public final AppointmentService appointments;
    public final DocumentService documents;
    public final DashboardService dashboard;
    public final Io io = new Io();

    public ClientScreen clientScreen;
    public CaseScreen caseScreen;
    public AppointmentScreen appointmentScreen;
    public DocumentScreen documentScreen;

    public AppContext(DataStore store) {
        this(store, new Session());
    }

    public AppContext(DataStore store, Session session) {
        this.store = store;
        this.session = session;
        auth = new AuthService(store, session);
        users = new UserService(store, session);
        clients = new ClientService(store, session);
        cases = new CaseService(store, session);
        appointments = new AppointmentService(store, session);
        documents = new DocumentService(store, session);
        dashboard = new DashboardService(store, session, appointments);
    }

    public String clientName(String id) { return id == null ? "-" : store.clients.get(id).getFullName(); }
    public String caseTitle(String id) { return id == null ? "-" : store.cases.get(id).getTitle(); }
    public String userName(String id) { return id == null || !store.users.exists(id) ? "-" : store.users.get(id).getFullName(); }
}
