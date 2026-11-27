package com.lawfirm.ui;

import com.lawfirm.model.*;
import com.lawfirm.service.DashboardService.Summary;
import java.util.ArrayList;
import java.util.List;

/** Sign-in, dashboard and the main menu. */
public class App {
    private final AppContext ctx;
    private final Io io;

    public App(AppContext ctx) {
        this.ctx = ctx; this.io = ctx.io;
        ctx.clientScreen = new ClientScreen(ctx);
        ctx.caseScreen = new CaseScreen(ctx);
        ctx.appointmentScreen = new AppointmentScreen(ctx);
        ctx.documentScreen = new DocumentScreen(ctx);
    }

    public void run() {
        io.say("\n  BRIEF - Client Management System for Lawyers");
        try {
            if (!ctx.auth.hasUsers()) firstRun();
            while (true) {
                if (!ctx.session.isSignedIn() && !signIn()) return;
                mainMenu();
            }
        } catch (IllegalStateException endOfInput) {
            io.say("\n  Goodbye.");
        }
    }

    private void firstRun() {
        io.title("First-time setup");
        io.say("  Create the administrator account. You choose the password now; none is built in.");
        while (true) {
            try {
                String name = io.ask("Your full name"), email = io.ask("Email");
                ctx.auth.createFirstAdministrator(name, email, io.askSecret("Password (8+ characters)"));
                io.ok("Administrator created. Please sign in.");
                return;
            } catch (RuntimeException e) {
                if (e instanceof IllegalStateException) throw e;
                io.warn(e.getMessage());
            }
        }
    }

    private boolean signIn() {
        io.title("Sign in");
        for (int tries = 0; tries < 5; tries++) {
            String email = io.ask("Email (or type quit)");
            if (email.equalsIgnoreCase("quit")) return false;
            try { ctx.auth.login(email, io.askSecret("Password")); io.ok("Welcome, " + ctx.session.getUser().getFullName() + "."); return true; }
            catch (RuntimeException e) { if (e instanceof IllegalStateException) throw e; io.warn(e.getMessage()); }
        }
        io.warn("Too many failed attempts. Please start the program again.");
        return false;
    }

    private void mainMenu() {
        User me = ctx.session.getUser();
        List<Screen> screens = new ArrayList<>(List.of(ctx.clientScreen, ctx.caseScreen, ctx.appointmentScreen, ctx.documentScreen));
        if (me.canManageUsers()) screens.add(new UserScreen(ctx));
        while (ctx.session.isSignedIn()) {
            io.title("Main menu - " + me.getFullName() + " (" + me.getRole() + ")");
            io.say("  1. Dashboard");
            for (int i = 0; i < screens.size(); i++) io.say("  " + (i + 2) + ". " + screens.get(i).title());
            io.say("  " + (screens.size() + 2) + ". Change my password");
            io.say("  0. Sign out");
            String c = io.ask("Choose");
            if (c.equals("0")) { ctx.auth.logout(); io.say("  Signed out."); return; }
            if (c.equals("1")) { io.guard(this::dashboard); continue; }
            if (c.equals(String.valueOf(screens.size() + 2))) {
                io.guard(() -> { ctx.auth.changePassword(io.askSecret("Current password"), io.askSecret("New password (8+ characters)")); io.ok("Password changed."); });
                continue;
            }
            try {
                int n = Integer.parseInt(c) - 2;
                if (n >= 0 && n < screens.size()) { screens.get(n).run(); continue; }
            } catch (NumberFormatException ignored) { /* handled below */ }
            io.warn("Choose one of the listed numbers.");
        }
    }

    private void dashboard() {
        Summary s = ctx.dashboard.summary();
        io.title("Dashboard");
        io.say("  Active clients: " + s.activeClients);
        StringBuilder sb = new StringBuilder("  Cases: ");
        s.casesByStatus.forEach((k, v) -> { if (k != CaseStatus.ARCHIVED) sb.append(k).append(' ').append(v).append("   "); });
        io.say(sb.toString());
        io.say("\n  Upcoming appointments and hearings:");
        if (s.upcoming.isEmpty()) io.say("    none scheduled");
        s.upcoming.forEach(a -> io.say("    " + Fmt.range(a) + "  " + Fmt.clip(a.getTitle(), 26) + "  " + a.getType() + "  " + ctx.clientName(a.getClientId())));
        io.say("\n  Recently updated cases:");
        if (s.recentCases.isEmpty()) io.say("    no cases yet - add one from the Cases menu");
        s.recentCases.forEach(k -> io.say("    " + k.getId() + "  " + Fmt.clip(k.getTitle(), 30) + "  " + k.getStatus() + "  " + ctx.clientName(k.getClientId())));
        io.say("\n  Recently added clients:");
        if (s.recentClients.isEmpty()) io.say("    no clients yet - add one from the Clients menu");
        s.recentClients.forEach(c -> io.say("    " + c.getId() + "  " + Fmt.clip(c.getFullName(), 30) + "  " + c.getPhone()));
        io.ask("\n  Press Enter to return");
    }
}
