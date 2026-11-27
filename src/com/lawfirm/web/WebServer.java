package com.lawfirm.web;

import com.lawfirm.exception.*;
import com.lawfirm.model.*;
import com.lawfirm.service.*;
import com.lawfirm.store.DataStore;
import com.lawfirm.ui.AppContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Built-in HTTP server for local web access using pure JDK classes.
 */
public class WebServer {

    private final DataStore store;
    private final int port;
    private HttpServer server;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Session defaultSession = new Session();

    public WebServer(DataStore store, int port) {
        this.store = store;
        this.port = port;
    }

    public void start() throws IOException {
        // Auto-seed if database is empty so super admin & 15 firms exist immediately
        if (store.users.all().isEmpty()) {
            System.out.println("Auto-seeding initial database: Super Admin + 15 Law Firms + Demo Data...");
            Session initSession = new Session();
            AppContext initCtx = new AppContext(store, initSession);
            seedDemoData(initCtx, initSession);
        }

        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        // API endpoints
        server.createContext("/api/", new ApiHandler());

        // Web frontend
        server.createContext("/", new StaticHandler());

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public int getPort() { return port; }

    private Session resolveSession(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        String sid = null;
        if (cookieHeader != null) {
            for (String part : cookieHeader.split(";")) {
                part = part.trim();
                if (part.startsWith("sid=")) {
                    sid = part.substring(4);
                    break;
                }
            }
        }
        if (sid == null) {
            sid = exchange.getRequestHeaders().getFirst("X-Session-ID");
        }

        if (sid != null && sessions.containsKey(sid)) {
            return sessions.get(sid);
        }

        return defaultSession;
    }

    private void attachSession(HttpExchange exchange, Session session) {
        String sid = UUID.randomUUID().toString();
        sessions.put(sid, session);
        exchange.getResponseHeaders().add("Set-Cookie", "sid=" + sid + "; Path=/; HttpOnly; SameSite=Lax");
        exchange.getResponseHeaders().add("X-Session-ID", sid);
    }

    private class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Session-ID");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            Session session = resolveSession(exchange);
            AppContext ctx = new AppContext(store, session);

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod().toUpperCase();
            Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

            try {
                Object result = null;

                if (path.equals("/api/status")) {
                    Map<String, Object> status = new LinkedHashMap<>();
                    status.put("hasUsers", ctx.auth.hasUsers());
                    status.put("user", session.isSignedIn() ? JsonUtil.toMap(session.getUser()) : null);
                    status.put("usersCount", store.users.all().size());
                    status.put("firmsCount", store.firms.all().size());
                    result = status;

                } else if (path.equals("/api/setup") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String name = (String) body.get("name");
                    String email = (String) body.get("email");
                    String password = (String) body.get("password");
                    User admin = ctx.auth.createFirstAdministrator(name, email, password != null ? password.toCharArray() : new char[0]);
                    session.setUser(admin);
                    attachSession(exchange, session);
                    result = JsonUtil.toMap(admin);

                } else if (path.equals("/api/login") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String email = (String) body.get("email");
                    String password = (String) body.get("password");
                    User user = ctx.auth.login(email, password != null ? password.toCharArray() : new char[0]);
                    session.setUser(user);
                    attachSession(exchange, session);
                    result = JsonUtil.toMap(user);

                } else if (path.equals("/api/register-firm") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String firmName = (String) body.get("firmName");
                    String address = (String) body.get("address");
                    String phone = (String) body.get("phone");
                    String firmEmail = (String) body.get("firmEmail");
                    String specialization = (String) body.get("specialization");
                    String adminName = (String) body.get("adminName");
                    String adminEmail = (String) body.get("adminEmail");
                    String password = (String) body.get("password");
                    LawFirm firm = ctx.auth.registerFirm(firmName, address, phone, firmEmail, specialization,
                            adminName, adminEmail, password != null ? password.toCharArray() : new char[0]);
                    result = JsonUtil.toMap(firm, ctx);

                } else if (path.equals("/api/register-lawyer") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String name = (String) body.get("name");
                    String email = (String) body.get("email");
                    String password = (String) body.get("password");
                    String firmId = (String) body.get("firmId");
                    User lawyer = ctx.auth.registerLawyer(name, email, password != null ? password.toCharArray() : new char[0], firmId);
                    result = JsonUtil.toMap(lawyer);

                } else if (path.equals("/api/register-client") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String name = (String) body.get("name");
                    String email = (String) body.get("email");
                    String password = (String) body.get("password");
                    String firmId = (String) body.get("firmId");
                    User client = ctx.auth.registerClient(name, email, password != null ? password.toCharArray() : new char[0], firmId);
                    result = JsonUtil.toMap(client);

                } else if (path.equals("/api/approve-lawyer") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String lawyerId = (String) body.get("lawyerId");
                    User lawyer = ctx.auth.approveLawyer(lawyerId);
                    result = JsonUtil.toMap(lawyer);

                } else if (path.equals("/api/reject-lawyer") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String lawyerId = (String) body.get("lawyerId");
                    User lawyer = ctx.auth.rejectLawyer(lawyerId);
                    result = JsonUtil.toMap(lawyer);

                } else if (path.equals("/api/firms")) {
                    if ("GET".equals(method)) {
                        List<Map<String, Object>> list = new ArrayList<>();
                        for (LawFirm f : store.firms.all()) list.add(JsonUtil.toMap(f, ctx));
                        result = list;
                    }

                } else if (path.equals("/api/firms/update") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    LawFirm firm = store.firms.get(id);
                    if (body.containsKey("name")) firm.setName((String) body.get("name"));
                    if (body.containsKey("address")) firm.setAddress((String) body.get("address"));
                    if (body.containsKey("phone")) firm.setPhone((String) body.get("phone"));
                    if (body.containsKey("email")) firm.setEmail((String) body.get("email"));
                    if (body.containsKey("specialization")) firm.setSpecialization((String) body.get("specialization"));
                    if (body.containsKey("active")) firm.setActive(Boolean.TRUE.equals(body.get("active")));
                    store.save();
                    result = JsonUtil.toMap(firm, ctx);

                } else if (path.equals("/api/firms/delete") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    store.firms.remove(id);
                    store.save();
                    result = Map.of("success", true);

                } else if (path.equals("/api/pending-lawyers")) {
                    if ("GET".equals(method)) {
                        User user = ctx.auth.currentUserPublic();
                        List<Map<String, Object>> list = new ArrayList<>();
                        if (user.getRole() == Role.SUPER_ADMIN) {
                            for (User u : store.users.filter(u2 -> u2.getRole() == Role.LAWYER && !u2.isApproved() && u2.isActive())) {
                                Map<String, Object> um = JsonUtil.toMap(u);
                                if (u.getFirmId() != null && store.firms.exists(u.getFirmId())) {
                                    um.put("firmName", store.firms.get(u.getFirmId()).getName());
                                }
                                list.add(um);
                            }
                        } else if (user.getFirmId() != null) {
                            LawFirm firm = store.firms.get(user.getFirmId());
                            for (String lid : firm.getPendingLawyerIds()) {
                                if (store.users.exists(lid)) {
                                    Map<String, Object> um = JsonUtil.toMap(store.users.get(lid));
                                    um.put("firmName", firm.getName());
                                    list.add(um);
                                }
                            }
                        }
                        result = list;
                    }

                } else if (path.equals("/api/notifications")) {
                    if ("GET".equals(method)) {
                        User user = session.getUser();
                        if (user != null) {
                            List<Map<String, Object>> list = new ArrayList<>();
                            for (Notification n : store.notifications.filter(n2 -> n2.getTargetUserId().equals(user.getId()))) {
                                list.add(JsonUtil.toMap(n));
                            }
                            list.sort((a, b) -> b.get("createdAt").toString().compareTo(a.get("createdAt").toString()));
                            result = list;
                        } else {
                            result = Collections.emptyList();
                        }
                    }

                } else if (path.equals("/api/notifications/read") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    Notification n = store.notifications.get(id);
                    n.markRead();
                    store.save();
                    result = JsonUtil.toMap(n);

                } else if (path.equals("/api/quick-switch") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String userId = (String) body.get("userId");
                    User user = store.users.get(userId);
                    if (user != null && user.isActive()) {
                        session.setUser(user);
                        attachSession(exchange, session);
                        result = JsonUtil.toMap(user);
                    } else {
                        throw new ValidationException("User not found or inactive.");
                    }

                } else if (path.equals("/api/logout") && "POST".equals(method)) {
                    ctx.auth.logout();
                    result = Map.of("success", true);

                } else if (path.equals("/api/dashboard")) {
                    result = JsonUtil.toMap(ctx.dashboard.summary(), ctx);

                } else if (path.equals("/api/clients")) {
                    if ("GET".equals(method)) {
                        String q = query.get("q");
                        String typeStr = query.get("type");
                        ClientType type = (typeStr != null && !typeStr.isEmpty()) ? ClientType.valueOf(typeStr) : null;
                        String scopeStr = query.getOrDefault("scope", "ACTIVE");
                        ClientService.Scope scope = ClientService.Scope.valueOf(scopeStr);
                        List<Client> clients = ctx.clients.search(q, type, scope, null);
                        List<Map<String, Object>> list = new ArrayList<>();
                        for (Client c : clients) list.add(JsonUtil.toMap(c));
                        result = list;
                    } else if ("POST".equals(method)) {
                        Map<String, Object> body = readJsonBody(exchange);
                        String name = (String) body.get("name");
                        String typeStr = (String) body.getOrDefault("type", "INDIVIDUAL");
                        String phone = (String) body.get("phone");
                        String email = (String) body.get("email");
                        String address = (String) body.get("address");
                        String notes = (String) body.get("notes");
                        Client c = ctx.clients.create(name, ClientType.valueOf(typeStr), phone, email, address, notes);
                        result = JsonUtil.toMap(c);
                    }

                } else if (path.equals("/api/clients/update") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    String name = (String) body.get("name");
                    String typeStr = (String) body.getOrDefault("type", "INDIVIDUAL");
                    String phone = (String) body.get("phone");
                    String email = (String) body.get("email");
                    String address = (String) body.get("address");
                    String notes = (String) body.get("notes");
                    ctx.clients.update(id, name, ClientType.valueOf(typeStr), phone, email, address, notes);
                    result = JsonUtil.toMap(ctx.clients.get(id));

                } else if (path.equals("/api/clients/archive") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    ctx.clients.archive(id);
                    result = JsonUtil.toMap(ctx.clients.get(id));

                } else if (path.equals("/api/clients/restore") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    ctx.clients.restore(id);
                    result = JsonUtil.toMap(ctx.clients.get(id));

                } else if (path.equals("/api/cases")) {
                    User currUser = session.getUser();
                    if ("GET".equals(method)) {
                        String q = query.get("q");
                        String statusStr = query.get("status");
                        CaseStatus status = (statusStr != null && !statusStr.isEmpty() && !statusStr.equals("ALL")) ? CaseStatus.valueOf(statusStr) : null;
                        String lawyerId = query.get("lawyerId");
                        if (lawyerId != null && lawyerId.isEmpty()) lawyerId = null;

                        List<LegalCase> allCases = ctx.cases.search(q, status, lawyerId, null);
                        List<LegalCase> filteredCases;

                        if (currUser != null && currUser.getRole() == Role.LAWYER) {
                            // Lawyer sees cases assigned to them
                            filteredCases = allCases.stream().filter(k -> currUser.getId().equals(k.getAssignedLawyerId())).collect(Collectors.toList());
                        } else if (currUser != null && currUser.getRole() == Role.CLIENT) {
                            // Client sees their own cases
                            Client cl = store.clients.filter(c -> c.getEmail().equalsIgnoreCase(currUser.getEmail())).stream().findFirst().orElse(null);
                            String cid = cl != null ? cl.getId() : "NONE";
                            filteredCases = allCases.stream().filter(k -> cid.equals(k.getClientId())).collect(Collectors.toList());
                        } else if (currUser != null && (currUser.getRole() == Role.FIRM_ADMIN || currUser.getRole() == Role.ADMINISTRATOR) && currUser.getFirmId() != null) {
                            // Firm Admin sees all cases for lawyers in their firm
                            String fId = currUser.getFirmId();
                            filteredCases = allCases.stream().filter(k -> {
                                if (k.getAssignedLawyerId() != null && store.users.exists(k.getAssignedLawyerId())) {
                                    return fId.equals(store.users.get(k.getAssignedLawyerId()).getFirmId());
                                }
                                return true;
                            }).collect(Collectors.toList());
                        } else {
                            // Super Admin or unassigned
                            filteredCases = allCases;
                        }

                        List<Map<String, Object>> list = new ArrayList<>();
                        for (LegalCase k : filteredCases) list.add(JsonUtil.toMap(k, ctx));
                        result = list;

                    } else if ("POST".equals(method)) {
                        Map<String, Object> body = readJsonBody(exchange);
                        String clientId = (String) body.get("clientId");
                        String title = (String) body.get("title");
                        String ref = (String) body.get("reference");
                        String caseType = (String) body.get("caseType");
                        String court = (String) body.get("court");
                        String desc = (String) body.get("description");
                        String lawyerId = (String) body.get("lawyerId");
                        if (lawyerId != null && lawyerId.isBlank()) lawyerId = null;
                        String filingStr = (String) body.get("filingDate");
                        String hearingStr = (String) body.get("nextHearingDate");
                        LocalDate filing = (filingStr != null && !filingStr.isBlank()) ? LocalDate.parse(filingStr) : null;
                        LocalDate hearing = (hearingStr != null && !hearingStr.isBlank()) ? LocalDate.parse(hearingStr) : null;

                        // Auto-link client record for logged-in CLIENT user
                        if (currUser != null && currUser.getRole() == Role.CLIENT) {
                            Client cl = store.clients.filter(c -> c.getEmail().equalsIgnoreCase(currUser.getEmail())).stream().findFirst().orElse(null);
                            if (cl == null) {
                                cl = ctx.clients.create(currUser.getFullName(), ClientType.INDIVIDUAL, "+91 98000 00000", currUser.getEmail(), "Client Address", "Registered Client User");
                            }
                            clientId = cl.getId();
                        }

                        LegalCase k = ctx.cases.create(clientId, title, ref, caseType, court, desc, lawyerId, filing, hearing);

                        // Notifications to chosen lawyer and firm admin
                        if (k.getAssignedLawyerId() != null && store.users.exists(k.getAssignedLawyerId())) {
                            User lawyer = store.users.get(k.getAssignedLawyerId());
                            String cName = store.clients.exists(k.getClientId()) ? store.clients.get(k.getClientId()).getFullName() : "Client";
                            Notification nLawyer = new Notification(store.notifications.nextId(), lawyer.getId(),
                                    currUser != null ? currUser.getId() : null,
                                    Notification.NotifType.CASE_ASSIGNED,
                                    "New case assigned: \"" + k.getTitle() + "\" for client " + cName + ".",
                                    k.getId());
                            store.notifications.save(nLawyer);

                            if (lawyer.getFirmId() != null && store.firms.exists(lawyer.getFirmId())) {
                                LawFirm firm = store.firms.get(lawyer.getFirmId());
                                Notification nAdmin = new Notification(store.notifications.nextId(), firm.getAdminUserId(),
                                        currUser != null ? currUser.getId() : null,
                                        Notification.NotifType.CASE_ASSIGNED,
                                        "New case registered: \"" + k.getTitle() + "\" by " + cName + " assigned to " + lawyer.getFullName() + ".",
                                        k.getId());
                                store.notifications.save(nAdmin);
                            }
                            store.save();
                        }

                        result = JsonUtil.toMap(k, ctx);
                    }

                } else if (path.equals("/api/cases/update") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    String title = (String) body.get("title");
                    String ref = (String) body.get("reference");
                    String caseType = (String) body.get("caseType");
                    String court = (String) body.get("court");
                    String desc = (String) body.get("description");
                    String lawyerId = (String) body.get("lawyerId");
                    if (lawyerId != null && lawyerId.isBlank()) lawyerId = null;
                    String filingStr = (String) body.get("filingDate");
                    String hearingStr = (String) body.get("nextHearingDate");
                    LocalDate filing = (filingStr != null && !filingStr.isBlank()) ? LocalDate.parse(filingStr) : null;
                    LocalDate hearing = (hearingStr != null && !hearingStr.isBlank()) ? LocalDate.parse(hearingStr) : null;
                    ctx.cases.update(id, title, ref, caseType, court, desc, lawyerId, filing, hearing);
                    result = JsonUtil.toMap(ctx.cases.get(id), ctx);

                } else if (path.equals("/api/cases/status") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    String statusStr = (String) body.get("status");
                    ctx.cases.setStatus(id, CaseStatus.valueOf(statusStr));
                    result = JsonUtil.toMap(ctx.cases.get(id), ctx);

                } else if (path.equals("/api/appointments")) {
                    User currUser = session.getUser();
                    if ("GET".equals(method)) {
                        boolean upcomingOnly = Boolean.parseBoolean(query.getOrDefault("upcomingOnly", "false"));
                        String statusStr = query.get("status");
                        AppointmentStatus status = (statusStr != null && !statusStr.isEmpty() && !statusStr.equals("ALL")) ? AppointmentStatus.valueOf(statusStr) : null;
                        String clientId = query.get("clientId");
                        if (clientId != null && clientId.isEmpty()) clientId = null;

                        List<Appointment> apps = ctx.appointments.list(upcomingOnly, status, clientId);
                        List<Appointment> filtered;

                        if (currUser != null && currUser.getRole() == Role.LAWYER) {
                            filtered = apps.stream().filter(a -> currUser.getId().equals(a.getLawyerId())).collect(Collectors.toList());
                        } else if (currUser != null && currUser.getRole() == Role.CLIENT) {
                            Client cl = store.clients.filter(c -> c.getEmail().equalsIgnoreCase(currUser.getEmail())).stream().findFirst().orElse(null);
                            String cid = cl != null ? cl.getId() : "NONE";
                            filtered = apps.stream().filter(a -> cid.equals(a.getClientId())).collect(Collectors.toList());
                        } else if (currUser != null && (currUser.getRole() == Role.FIRM_ADMIN || currUser.getRole() == Role.ADMINISTRATOR) && currUser.getFirmId() != null) {
                            String fId = currUser.getFirmId();
                            filtered = apps.stream().filter(a -> {
                                if (a.getLawyerId() != null && store.users.exists(a.getLawyerId())) {
                                    return fId.equals(store.users.get(a.getLawyerId()).getFirmId());
                                }
                                return true;
                            }).collect(Collectors.toList());
                        } else {
                            filtered = apps;
                        }

                        List<Map<String, Object>> list = new ArrayList<>();
                        for (Appointment a : filtered) list.add(JsonUtil.toMap(a, ctx));
                        result = list;

                    } else if ("POST".equals(method)) {
                        Map<String, Object> body = readJsonBody(exchange);
                        String clientId = (String) body.get("clientId");
                        String caseId = (String) body.get("caseId");
                        if (caseId != null && caseId.isBlank()) caseId = null;
                        String lawyerId = (String) body.get("lawyerId");
                        if (lawyerId != null && lawyerId.isBlank()) lawyerId = null;
                        String title = (String) body.get("title");
                        String typeStr = (String) body.getOrDefault("type", "CONSULTATION");
                        String startStr = (String) body.get("start");
                        String endStr = (String) body.get("end");
                        String loc = (String) body.get("location");
                        String notes = (String) body.get("notes");
                        boolean allowConflict = Boolean.TRUE.equals(body.get("allowConflict"));
                        LocalDateTime start = LocalDateTime.parse(startStr);
                        LocalDateTime end = LocalDateTime.parse(endStr);

                        // Auto-link client record for logged-in CLIENT user
                        if (currUser != null && currUser.getRole() == Role.CLIENT) {
                            Client cl = store.clients.filter(c -> c.getEmail().equalsIgnoreCase(currUser.getEmail())).stream().findFirst().orElse(null);
                            if (cl == null) {
                                cl = ctx.clients.create(currUser.getFullName(), ClientType.INDIVIDUAL, "+91 98000 00000", currUser.getEmail(), "Client Address", "Registered Client User");
                            }
                            clientId = cl.getId();
                        }

                        Appointment a = ctx.appointments.schedule(clientId, caseId, lawyerId, title, AppointmentType.valueOf(typeStr),
                                start, end, loc, notes, allowConflict);

                        // Notifications to chosen lawyer and firm admin
                        if (a.getLawyerId() != null && store.users.exists(a.getLawyerId())) {
                            User lawyer = store.users.get(a.getLawyerId());
                            String cName = store.clients.exists(a.getClientId()) ? store.clients.get(a.getClientId()).getFullName() : "Client";
                            String timeStr = a.getStart().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
                            Notification nLawyer = new Notification(store.notifications.nextId(), lawyer.getId(),
                                    currUser != null ? currUser.getId() : null,
                                    Notification.NotifType.APPOINTMENT_REQUEST,
                                    "Appointment scheduled: \"" + a.getTitle() + "\" with " + cName + " on " + timeStr + ".",
                                    a.getId());
                            store.notifications.save(nLawyer);

                            if (lawyer.getFirmId() != null && store.firms.exists(lawyer.getFirmId())) {
                                LawFirm firm = store.firms.get(lawyer.getFirmId());
                                Notification nAdmin = new Notification(store.notifications.nextId(), firm.getAdminUserId(),
                                        currUser != null ? currUser.getId() : null,
                                        Notification.NotifType.APPOINTMENT_REQUEST,
                                        "New appointment: \"" + a.getTitle() + "\" for " + lawyer.getFullName() + " with " + cName + " on " + timeStr + ".",
                                        a.getId());
                                store.notifications.save(nAdmin);
                            }
                            store.save();
                        }

                        result = JsonUtil.toMap(a, ctx);
                    }

                } else if (path.equals("/api/appointments/reschedule") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    String caseId = (String) body.get("caseId");
                    if (caseId != null && caseId.isBlank()) caseId = null;
                    String lawyerId = (String) body.get("lawyerId");
                    if (lawyerId != null && lawyerId.isBlank()) lawyerId = null;
                    String title = (String) body.get("title");
                    String typeStr = (String) body.getOrDefault("type", "CONSULTATION");
                    String startStr = (String) body.get("start");
                    String endStr = (String) body.get("end");
                    String loc = (String) body.get("location");
                    String notes = (String) body.get("notes");
                    boolean allowConflict = Boolean.TRUE.equals(body.get("allowConflict"));
                    LocalDateTime start = LocalDateTime.parse(startStr);
                    LocalDateTime end = LocalDateTime.parse(endStr);
                    ctx.appointments.reschedule(id, caseId, lawyerId, title, AppointmentType.valueOf(typeStr),
                            start, end, loc, notes, allowConflict);
                    result = JsonUtil.toMap(ctx.appointments.get(id), ctx);

                } else if (path.equals("/api/appointments/complete") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    ctx.appointments.complete(id);
                    result = JsonUtil.toMap(ctx.appointments.get(id), ctx);

                } else if (path.equals("/api/appointments/cancel") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    ctx.appointments.cancel(id);
                    result = JsonUtil.toMap(ctx.appointments.get(id), ctx);

                } else if (path.equals("/api/users")) {
                    if ("GET".equals(method)) {
                        List<Map<String, Object>> list = new ArrayList<>();
                        for (User u : store.users.all()) {
                            Map<String, Object> um = JsonUtil.toMap(u);
                            if (u.getFirmId() != null && store.firms.exists(u.getFirmId())) {
                                um.put("firmName", store.firms.get(u.getFirmId()).getName());
                            }
                            list.add(um);
                        }
                        result = list;
                    } else if ("POST".equals(method)) {
                        Map<String, Object> body = readJsonBody(exchange);
                        String roleStr = (String) body.get("role");
                        String name = (String) body.get("name");
                        String email = (String) body.get("email");
                        String password = (String) body.get("password");
                        User u = ctx.users.create(Role.valueOf(roleStr), name, email, password != null ? password.toCharArray() : new char[0]);
                        result = JsonUtil.toMap(u);
                    }

                } else if (path.equals("/api/users/role") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    String roleStr = (String) body.get("role");
                    User u = ctx.users.changeRole(id, Role.valueOf(roleStr));
                    result = JsonUtil.toMap(u);

                } else if (path.equals("/api/users/active") && "POST".equals(method)) {
                    Map<String, Object> body = readJsonBody(exchange);
                    String id = (String) body.get("id");
                    boolean active = Boolean.TRUE.equals(body.get("active"));
                    ctx.users.setActive(id, active);
                    result = JsonUtil.toMap(store.users.get(id));

                } else if (path.equals("/api/seed") && "POST".equals(method)) {
                    result = seedDemoData(ctx, session);

                } else {
                    sendJson(exchange, 404, Map.of("error", "API route not found: " + path));
                    return;
                }

                sendJson(exchange, 200, Map.of("ok", true, "data", result != null ? result : Map.of()));

            } catch (SchedulingConflictException e) {
                List<Map<String, Object>> conflicts = new ArrayList<>();
                for (Appointment cl : e.getConflicts()) conflicts.add(JsonUtil.toMap(cl, ctx));
                sendJson(exchange, 409, Map.of("error", "Scheduling conflict detected for lawyer.", "conflicts", conflicts, "canOverride", true));
            } catch (ValidationException | NotFoundException | PermissionDeniedException e) {
                sendJson(exchange, 400, Map.of("error", e.getMessage()));
            } catch (Exception e) {
                e.printStackTrace();
                sendJson(exchange, 500, Map.of("error", "Server error: " + e.getMessage()));
            }
        }
    }

    private Map<String, Object> seedDemoData(AppContext ctx, Session session) {
        // Create Super Admin if no users exist
        User superAdmin;
        if (!ctx.auth.hasUsers()) {
            superAdmin = ctx.auth.createFirstAdministrator("Nazeer Shaquib", "nazeershaquib844@gmail.com", "ABcd@1234".toCharArray());
        } else {
            superAdmin = store.users.all().stream().filter(u -> u.getRole() == Role.SUPER_ADMIN).findFirst().orElse(null);
            if (superAdmin == null) {
                superAdmin = store.users.all().stream().filter(u -> u.canManageUsers()).findFirst().orElse(null);
            }
        }

        session.setUser(superAdmin);
        ctx.session.setUser(superAdmin);

        // Create 15 sample law firms with admin credentials if none exist
        if (store.firms.all().isEmpty()) {
            String[][] firmData = {
                {"Sharma & Associates", "Connaught Place, New Delhi", "+91 11 2334 5678", "admin@sharmalaw.in", "Corporate Law", "Rajesh Sharma", "rajesh@sharmalaw.in"},
                {"Patel Legal Solutions", "SG Highway, Ahmedabad", "+91 79 2657 8901", "admin@patellegal.in", "Civil Litigation", "Priya Patel", "priya@patellegal.in"},
                {"Gupta & Partners", "Park Street, Kolkata", "+91 33 2265 4321", "admin@guptapartners.in", "Criminal Defense", "Arun Gupta", "arun@guptapartners.in"},
                {"Reddy Law Chambers", "Banjara Hills, Hyderabad", "+91 40 2355 6789", "admin@reddylaw.in", "Family Law", "Lakshmi Reddy", "lakshmi@reddylaw.in"},
                {"Khan & Khan Advocates", "Hazratganj, Lucknow", "+91 522 2612 3456", "admin@khankhan.in", "Property Law", "Imran Khan", "imran@khankhan.in"},
                {"Desai Legal Associates", "Nariman Point, Mumbai", "+91 22 2282 7890", "admin@desailegal.in", "Intellectual Property", "Meera Desai", "meera@desailegal.in"},
                {"Singh Law Firm", "Sector 17, Chandigarh", "+91 172 2744 5678", "admin@singhlaw.in", "Taxation & Finance", "Harpreet Singh", "harpreet@singhlaw.in"},
                {"Nair & Associates", "MG Road, Kochi", "+91 484 2351 2345", "admin@nairassoc.in", "Maritime & Admiralty", "Suresh Nair", "suresh@nairassoc.in"},
                {"Joshi Legal Services", "FC Road, Pune", "+91 20 2567 8901", "admin@joshilegal.in", "Labor & Employment", "Anita Joshi", "anita@joshilegal.in"},
                {"Chatterjee & Co.", "Salt Lake, Kolkata", "+91 33 2337 4567", "admin@chatterjeeco.in", "Banking & Securities", "Siddharth Chatterjee", "siddharth@chatterjeeco.in"},
                {"Iyer Law Office", "T Nagar, Chennai", "+91 44 2434 5678", "admin@iyerlaw.in", "Constitutional Law", "Venkatesh Iyer", "venkatesh@iyerlaw.in"},
                {"Mishra & Associates", "Gomti Nagar, Lucknow", "+91 522 2325 6789", "admin@mishralaw.in", "Environmental Law", "Deepak Mishra", "deepak@mishralaw.in"},
                {"Kapoor Legal Advisors", "Rajouri Garden, Delhi", "+91 11 2541 7890", "admin@kapoorlaw.in", "Real Estate Law", "Neha Kapoor", "neha@kapoorlaw.in"},
                {"Verma & Verma", "Civil Lines, Jaipur", "+91 141 2222 3456", "admin@vermaverma.in", "Insurance Law", "Rohit Verma", "rohit@vermaverma.in"},
                {"Bose Legal Chamber", "Esplanade, Kolkata", "+91 33 2248 9012", "admin@boselegal.in", "International Trade", "Amitabh Bose", "amitabh@boselegal.in"}
            };

            for (String[] fd : firmData) {
                ctx.auth.registerFirm(fd[0], fd[1], fd[2], fd[3], fd[4], fd[5], fd[6], "Admin@1234".toCharArray());
            }

            // Approved lawyers
            String[][] lawyerData = {
                {"Adv. Vikram Mehta", "vikram@sharmalaw.in", "FM-0001"},
                {"Adv. Kavita Rao", "kavita@sharmalaw.in", "FM-0001"},
                {"Adv. Nitin Agarwal", "nitin@patellegal.in", "FM-0002"},
                {"Adv. Sunita Das", "sunita@guptapartners.in", "FM-0003"},
                {"Adv. Arjun Malhotra", "arjun@reddylaw.in", "FM-0004"},
                {"Adv. Pooja Saxena", "pooja@desailegal.in", "FM-0006"},
            };

            for (String[] ld : lawyerData) {
                User lawyer = ctx.auth.registerLawyer(ld[0], ld[1], "Lawyer@1234".toCharArray(), ld[2]);
                session.setUser(superAdmin);
                ctx.session.setUser(superAdmin);
                ctx.auth.approveLawyer(lawyer.getId());
            }

            // Pending lawyers for testing approval workflow
            String[][] pendingLawyerData = {
                {"Adv. Tarun Bakshi", "tarun@sharmalaw.in", "FM-0001"},
                {"Adv. Ritu Chawla", "ritu@patellegal.in", "FM-0002"},
            };
            for (String[] pld : pendingLawyerData) {
                ctx.auth.registerLawyer(pld[0], pld[1], "Lawyer@1234".toCharArray(), pld[2]);
            }

            // Client legal records and client login accounts
            session.setUser(superAdmin);
            Client c1 = ctx.clients.create("Dr. Arishta Saxena", ClientType.INDIVIDUAL, "+91 98200 11223", "arishta.s@gmail.com", "A-42, Sector 62, Noida, UP", "Cardiologist; property inheritance matter");
            Client c2 = ctx.clients.create("Apex Logistics Pvt. Ltd.", ClientType.BUSINESS, "+91 98111 22334", "contact@apexlogistics.in", "Cyber City, DLF Phase 2, Gurugram", "Supply chain breach of contract dispute");
            Client c3 = ctx.clients.create("Vikramaditya Oberoi", ClientType.INDIVIDUAL, "+91 98990 33445", "v.oberoi@outlook.com", "Civil Lines, Delhi", "Consumer forum petition against real estate developer");

            ctx.auth.registerClient("Dr. Arishta Saxena", "arishta.s@gmail.com", "Client@1234".toCharArray(), "FM-0001");
            ctx.auth.registerClient("Apex Logistics Pvt. Ltd.", "contact@apexlogistics.in", "Client@1234".toCharArray(), "FM-0001");
            ctx.auth.registerClient("Vikramaditya Oberoi", "v.oberoi@outlook.com", "Client@1234".toCharArray(), "FM-0001");

            // Sample cases
            LocalDate today = LocalDate.now();
            List<User> lawyers = store.users.filter(u -> u.getRole() == Role.LAWYER && u.isApproved());
            String l1 = lawyers.size() > 0 ? lawyers.get(0).getId() : superAdmin.getId();
            String l2 = lawyers.size() > 1 ? lawyers.get(1).getId() : l1;

            LegalCase k1 = ctx.cases.create(c1.getId(), "Inheritance Partition Suit", "CS/2026/0412", "Civil Partition", "Delhi High Court", "Dispute over ancestral bungalow in Golf Links", l1, today.minusDays(30), today.plusDays(14));
            LegalCase k2 = ctx.cases.create(c2.getId(), "Apex vs. CargoFreight Arbitration", "ARB/2026/018", "Commercial Arbitration", "Delhi International Arbitration Centre", "Recovery of damages for delayed maritime shipment", l2, today.minusDays(45), today.plusDays(7));

            // Sample appointments
            LocalDateTime base = LocalDateTime.now().plusDays(2).withHour(11).withMinute(0).withSecond(0).withNano(0);
            try {
                ctx.appointments.schedule(c1.getId(), k1.getId(), l1, "Pre-Hearing Evidence Strategy", AppointmentType.CONSULTATION, base, base.plusHours(1), "Chamber 402, High Court Block", "Review certified sale deed copies", false);
                ctx.appointments.schedule(c2.getId(), k2.getId(), l2, "Arbitral Hearing - Evidence", AppointmentType.HEARING, base.plusDays(3).withHour(14), base.plusDays(3).withHour(16), "DIAC Courtroom 3", "Cross-examination of cargo surveyor", false);
            } catch (SchedulingConflictException ignored) {}
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Demo data seeded successfully.");
        res.put("superAdmin", JsonUtil.toMap(superAdmin));
        res.put("firmsCount", store.firms.all().size());
        res.put("usersCount", store.users.all().size());
        res.put("clientsCount", store.clients.all().size());
        res.put("casesCount", store.cases.all().size());
        res.put("appointmentsCount", store.appointments.all().size());
        return res;
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static Map<String, Object> readJsonBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        String body = out.toString(StandardCharsets.UTF_8);
        return JsonUtil.parseObject(body);
    }

    private static void sendJson(HttpExchange exchange, int status, Object data) throws IOException {
        byte[] bytes = JsonUtil.stringify(data).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            // Serve the single-page application UI
            byte[] htmlBytes = WebHtml.getIndexHtml().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, htmlBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(htmlBytes);
            }
        }
    }
}
