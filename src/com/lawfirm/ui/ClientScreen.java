package com.lawfirm.ui;

import com.lawfirm.model.*;
import com.lawfirm.service.ClientService.Scope;
import java.util.Comparator;
import java.util.List;

public class ClientScreen extends Screen {
    public ClientScreen(AppContext ctx) { super(ctx); }
    @Override public String title() { return "Clients"; }

    @Override public void run() {
        String c;
        while (!(c = menu("Find clients", "Add a client", "Open a client by ID")).equals("0")) {
            switch (c) {
                case "1": io.guard(this::find); break;
                case "2": io.guard(this::add); break;
                case "3": io.guard(() -> detail(ctx.clients.get(io.ask("Client ID")))); break;
                default: io.warn("Choose one of the listed numbers.");
            }
        }
    }

    private void find() {
        String q = io.ask("Search name, phone, email or ID (Enter for all)");
        ClientType type = io.choose("Type", ClientType.values(), true);
        String scope = io.ask("Show: A = active, R = archived, L = all (Enter = active)").toLowerCase();
        Scope s = scope.equals("r") ? Scope.ARCHIVED : scope.equals("l") ? Scope.ALL : Scope.ACTIVE;
        boolean newest = io.ask("Sort: N = newest first (Enter = name A-Z)").equalsIgnoreCase("n");
        Comparator<Client> order = newest ? Comparator.comparing(Client::getCreatedAt).reversed() : null;
        List<Client> found = ctx.clients.search(q, type, s, order);
        if (found.isEmpty()) { io.say("  No matching clients."); return; }
        Client picked = io.pick("Clients", found,
            c -> String.format("%-8s %-26s %-16s %s", c.getId(), Fmt.clip(c.getFullName(), 26), c.getPhone(), c.isArchived() ? "[archived]" : ""), Client::getId);
        if (picked != null) detail(picked);
    }

    private void add() {
        String name = io.ask("Full name");
        ClientType type = io.choose("Type", ClientType.values(), false);
        Client c = ctx.clients.create(name, type, io.ask("Phone"), io.askOptional("Email"), io.askOptional("Address"), io.askOptional("Notes"));
        io.ok("Client " + c.getId() + " created.");
    }

    void detail(Client c) {
        while (true) {
            c = ctx.clients.get(c.getId());
            io.title(c.getFullName() + "  (" + c.getId() + ")" + (c.isArchived() ? "  [ARCHIVED]" : ""));
            io.say("  Type: " + c.getType() + "   Phone: " + c.getPhone() + "   Email: " + Fmt.val(c.getEmail()));
            io.say("  Address: " + Fmt.val(c.getAddress()));
            io.say("  Notes: " + Fmt.val(c.getNotes()));
            io.say("  Added: " + Fmt.when(c.getCreatedAt()) + "   Updated: " + Fmt.when(c.getUpdatedAt()));
            io.say("\n  Cases:");
            List<LegalCase> cases = ctx.cases.forClient(c.getId());
            if (cases.isEmpty()) io.say("    none");
            cases.forEach(k -> io.say(String.format("    %-8s %-30s %s", k.getId(), Fmt.clip(k.getTitle(), 30), k.getStatus())));
            io.say("  Appointments:");
            List<Appointment> appts = ctx.appointments.forClient(c.getId());
            if (appts.isEmpty()) io.say("    none");
            appts.stream().limit(5).forEach(a -> io.say("    " + a.getId() + "  " + Fmt.range(a) + "  " + Fmt.clip(a.getTitle(), 24) + "  " + a.getStatus()));
            io.say("  Documents:");
            List<DocumentRecord> docs = ctx.documents.search(null, null, c.getId(), null);
            if (docs.isEmpty()) io.say("    none");
            docs.forEach(d -> io.say("    " + d.getId() + "  " + Fmt.clip(d.getTitle(), 30) + "  " + d.getCategory()));

            String a = io.ask("\n  E edit, A archive/restore, N new case, S schedule, U upload, Enter = back").toLowerCase();
            if (a.isEmpty()) return;
            final Client current = c;
            switch (a) {
                case "e": io.guard(() -> edit(current)); break;
                case "a": io.guard(() -> toggleArchive(current)); break;
                case "n": io.guard(() -> ctx.caseScreen.create(current.getId())); break;
                case "s": io.guard(() -> ctx.appointmentScreen.schedule(current.getId(), null)); break;
                case "u": io.guard(() -> ctx.documentScreen.upload(current.getId(), null)); break;
                default: io.warn("Choose one of the listed letters.");
            }
        }
    }

    private void edit(Client c) {
        ctx.clients.update(c.getId(), io.askKeep("Full name", c.getFullName()), c.getType(), io.askKeep("Phone", c.getPhone()),
            io.askKeep("Email", c.getEmail()), io.askKeep("Address", c.getAddress()), io.askKeep("Notes", c.getNotes()));
        io.ok("Client updated.");
    }

    private void toggleArchive(Client c) {
        if (c.isArchived()) { ctx.clients.restore(c.getId()); io.ok("Client restored."); }
        else if (io.confirm("Archive this client? Their records stay but leave active lists")) { ctx.clients.archive(c.getId()); io.ok("Client archived."); }
    }
}
