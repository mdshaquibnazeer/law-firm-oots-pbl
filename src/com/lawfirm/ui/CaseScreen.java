package com.lawfirm.ui;

import com.lawfirm.model.*;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class CaseScreen extends Screen {
    public CaseScreen(AppContext ctx) { super(ctx); }
    @Override public String title() { return "Cases"; }

    @Override public void run() {
        String c;
        while (!(c = menu("Find cases", "Add a case", "Open a case by ID")).equals("0")) {
            switch (c) {
                case "1": io.guard(this::find); break;
                case "2": io.guard(() -> create(null)); break;
                case "3": io.guard(() -> detail(ctx.cases.get(io.ask("Case ID")))); break;
                default: io.warn("Choose one of the listed numbers.");
            }
        }
    }

    private String lawyerId() {
        List<User> lawyers = ctx.users.assignable();
        lawyers.forEach(u -> io.say("   " + u.getId() + "  " + u.getFullName() + " (" + u.getRole() + ")"));
        String v = io.ask("Assigned lawyer ID (Enter for none)");
        return v.isEmpty() ? null : ctx.store.users.get(v).getId();
    }

    private void find() {
        String q = io.ask("Search title, reference or ID (Enter for all)");
        CaseStatus st = io.choose("Status", CaseStatus.values(), true);
        boolean mine = io.ask("Only my cases? (y/n)").equalsIgnoreCase("y");
        boolean hearing = io.ask("Sort by next hearing? (y/n, default = recently updated)").equalsIgnoreCase("y");
        Comparator<LegalCase> order = hearing ? Comparator.comparing(LegalCase::getNextHearingDate, Comparator.nullsLast(Comparator.naturalOrder())) : null;
        List<LegalCase> found = ctx.cases.search(q, st, mine ? ctx.session.getUser().getId() : null, order);
        if (found.isEmpty()) { io.say("  No matching cases."); return; }
        LegalCase picked = io.pick("Cases", found,
            k -> String.format("%-8s %-28s %-20s %-12s %s", k.getId(), Fmt.clip(k.getTitle(), 28), Fmt.clip(ctx.clientName(k.getClientId()), 20), k.getStatus(), Fmt.date(k.getNextHearingDate())), LegalCase::getId);
        if (picked != null) detail(picked);
    }

    void create(String clientId) {
        if (clientId == null) clientId = io.ask("Client ID");
        Client client = ctx.clients.get(clientId);
        io.say("  New case for " + client.getFullName());
        String title = io.ask("Case title");
        String ref = io.askOptional("Reference number");
        String type = io.ask("Case type (e.g. Civil, Criminal, Family)");
        String court = io.askOptional("Court");
        String desc = io.askOptional("Description");
        String lawyer = lawyerId();
        LocalDate filing = io.askDate("Filing date", false), hearing = io.askDate("Next hearing date", false);
        LegalCase c = ctx.cases.create(client.getId(), title, ref, type, court, desc, lawyer, filing, hearing);
        io.ok("Case " + c.getId() + " created.");
    }

    void detail(LegalCase k) {
        while (true) {
            k = ctx.cases.get(k.getId());
            io.title(k.getTitle() + "  (" + k.getId() + ")");
            io.say("  Client: " + ctx.clientName(k.getClientId()) + " (" + k.getClientId() + ")   Status: " + k.getStatus());
            io.say("  Reference: " + Fmt.val(k.getReferenceNumber()) + "   Type: " + k.getCaseType() + "   Court: " + Fmt.val(k.getCourt()));
            io.say("  Lawyer: " + ctx.userName(k.getAssignedLawyerId()) + "   Filed: " + Fmt.date(k.getFilingDate()) + "   Next hearing: " + Fmt.date(k.getNextHearingDate()));
            io.say("  Description: " + Fmt.val(k.getDescription()));
            io.say("\n  Appointments:");
            List<Appointment> appts = ctx.appointments.forCase(k.getId());
            if (appts.isEmpty()) io.say("    none");
            appts.forEach(a -> io.say("    " + a.getId() + "  " + Fmt.range(a) + "  " + Fmt.clip(a.getTitle(), 24) + "  " + a.getStatus()));
            io.say("  Documents:");
            List<DocumentRecord> docs = ctx.documents.search(null, null, null, k.getId());
            if (docs.isEmpty()) io.say("    none");
            docs.forEach(d -> io.say("    " + d.getId() + "  " + Fmt.clip(d.getTitle(), 30) + "  " + d.getCategory()));

            String a = io.ask("\n  E edit, T change status, A archive/reopen, S schedule, U upload, Enter = back").toLowerCase();
            if (a.isEmpty()) return;
            final LegalCase cur = k;
            switch (a) {
                case "e": io.guard(() -> edit(cur)); break;
                case "t": io.guard(() -> { ctx.cases.setStatus(cur.getId(), io.choose("New status", CaseStatus.values(), false)); io.ok("Status updated."); }); break;
                case "a": io.guard(() -> {
                    if (cur.isArchived()) { ctx.cases.setStatus(cur.getId(), CaseStatus.OPEN); io.ok("Case reopened."); }
                    else if (io.confirm("Archive this case?")) { ctx.cases.setStatus(cur.getId(), CaseStatus.ARCHIVED); io.ok("Case archived."); }
                }); break;
                case "s": io.guard(() -> ctx.appointmentScreen.schedule(cur.getClientId(), cur.getId())); break;
                case "u": io.guard(() -> ctx.documentScreen.upload(cur.getClientId(), cur.getId())); break;
                default: io.warn("Choose one of the listed letters.");
            }
        }
    }

    private void edit(LegalCase k) {
        String lawyer = io.confirm("Change the assigned lawyer?") ? lawyerId() : k.getAssignedLawyerId();
        LocalDate hearing = k.getNextHearingDate();
        if (io.confirm("Change the next hearing date?")) hearing = io.askDate("Next hearing date", false);
        ctx.cases.update(k.getId(), io.askKeep("Title", k.getTitle()), io.askKeep("Reference", k.getReferenceNumber()),
            io.askKeep("Case type", k.getCaseType()), io.askKeep("Court", k.getCourt()), io.askKeep("Description", k.getDescription()),
            lawyer, k.getFilingDate(), hearing);
        io.ok("Case updated.");
    }
}
