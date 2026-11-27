package com.lawfirm.ui;

import com.lawfirm.exception.SchedulingConflictException;
import com.lawfirm.model.*;
import java.time.*;
import java.util.List;

public class AppointmentScreen extends Screen {
    public AppointmentScreen(AppContext ctx) { super(ctx); }
    @Override public String title() { return "Appointments and hearings"; }

    @Override public void run() {
        String c;
        while (!(c = menu("Upcoming", "Past", "Schedule an appointment", "Open one by ID")).equals("0")) {
            switch (c) {
                case "1": io.guard(() -> list(true)); break;
                case "2": io.guard(() -> list(false)); break;
                case "3": io.guard(() -> schedule(io.ask("Client ID"), null)); break;
                case "4": io.guard(() -> detail(ctx.appointments.get(io.ask("Appointment ID")))); break;
                default: io.warn("Choose one of the listed numbers.");
            }
        }
    }

    private void list(boolean upcoming) {
        AppointmentStatus st = io.choose("Status filter", AppointmentStatus.values(), true);
        List<Appointment> rows = ctx.appointments.list(upcoming, st, null);
        Appointment a = io.pick(upcoming ? "Upcoming" : "Past", rows,
            x -> String.format("%-8s %-28s %-24s %-11s %s", x.getId(), Fmt.range(x), Fmt.clip(x.getTitle(), 24), x.getStatus(), Fmt.clip(ctx.clientName(x.getClientId()), 18)), Appointment::getId);
        if (a != null) detail(a);
    }

    private String lawyerId(String current) {
        ctx.users.assignable().forEach(u -> io.say("   " + u.getId() + "  " + u.getFullName()));
        String v = io.ask("Assigned lawyer ID" + (current == null ? " (Enter for none)" : " [" + current + "]"));
        return v.isEmpty() ? current : ctx.store.users.get(v).getId();
    }

    private LocalDateTime[] askWindow(LocalDate defDate) {
        LocalDate d = io.askDate("Date", true);
        LocalTime s = io.askTime("Start time"), e = io.askTime("End time");
        return new LocalDateTime[] { d.atTime(s), d.atTime(e) };
    }

    void schedule(String clientId, String caseId) {
        Client client = ctx.clients.get(clientId);
        io.say("  New appointment for " + client.getFullName());
        if (caseId == null) {
            String v = io.askOptional("Case ID");
            caseId = v.isEmpty() ? null : ctx.cases.get(v).getId();
        }
        String title = io.ask("Title or purpose");
        AppointmentType type = io.choose("Type", AppointmentType.values(), false);
        String lawyer = lawyerId(null);
        LocalDateTime[] w = askWindow(null);
        String loc = io.askOptional("Location"), notes = io.askOptional("Notes");
        try {
            Appointment a = ctx.appointments.schedule(client.getId(), caseId, lawyer, title, type, w[0], w[1], loc, notes, false);
            io.ok("Appointment " + a.getId() + " scheduled.");
        } catch (SchedulingConflictException e) {
            warnConflicts(e);
            if (io.confirm("Schedule anyway")) {
                try { io.ok("Appointment " + ctx.appointments.schedule(client.getId(), caseId, lawyer, title, type, w[0], w[1], loc, notes, true).getId() + " scheduled."); }
                catch (SchedulingConflictException impossible) { io.warn(impossible.getMessage()); }
            } else io.say("  Nothing was saved.");
        }
    }

    private void warnConflicts(SchedulingConflictException e) {
        io.warn(e.getMessage());
        e.getConflicts().forEach(x -> io.say("     " + x.getId() + "  " + Fmt.range(x) + "  " + x.getTitle()));
    }

    void detail(Appointment a) {
        while (true) {
            a = ctx.appointments.get(a.getId());
            io.title(a.getTitle() + "  (" + a.getId() + ")");
            io.say("  When: " + Fmt.range(a) + "   Type: " + a.getType() + "   Status: " + a.getStatus());
            io.say("  Client: " + ctx.clientName(a.getClientId()) + "   Case: " + ctx.caseTitle(a.getCaseId()) + "   Lawyer: " + ctx.userName(a.getLawyerId()));
            io.say("  Location: " + Fmt.val(a.getLocation()) + "   Notes: " + Fmt.val(a.getNotes()));
            if (!a.isActive()) { io.ask("  (Closed appointment) Press Enter to go back"); return; }
            String c = io.ask("\n  R reschedule or edit, C complete, X cancel, Enter = back").toLowerCase();
            if (c.isEmpty()) return;
            final Appointment cur = a;
            switch (c) {
                case "r": io.guard(() -> reschedule(cur)); break;
                case "c": io.guard(() -> { ctx.appointments.complete(cur.getId()); io.ok("Marked as completed."); }); break;
                case "x": io.guard(() -> { if (io.confirm("Cancel this appointment")) { ctx.appointments.cancel(cur.getId()); io.ok("Appointment cancelled."); } }); break;
                default: io.warn("Choose one of the listed letters.");
            }
        }
    }

    private void reschedule(Appointment a) {
        String title = io.askKeep("Title", a.getTitle());
        String lawyer = lawyerId(a.getLawyerId());
        LocalDateTime start = a.getStart(), end = a.getEnd();
        if (io.confirm("Change the date or time")) { LocalDateTime[] w = askWindow(null); start = w[0]; end = w[1]; }
        String loc = io.askKeep("Location", a.getLocation()), notes = io.askKeep("Notes", a.getNotes());
        try {
            ctx.appointments.reschedule(a.getId(), a.getCaseId(), lawyer, title, a.getType(), start, end, loc, notes, false);
            io.ok("Appointment updated.");
        } catch (SchedulingConflictException e) {
            warnConflicts(e);
            if (io.confirm("Save anyway")) {
                try { ctx.appointments.reschedule(a.getId(), a.getCaseId(), lawyer, title, a.getType(), start, end, loc, notes, true); io.ok("Appointment updated."); }
                catch (SchedulingConflictException impossible) { io.warn(impossible.getMessage()); }
            }
        }
    }
}
