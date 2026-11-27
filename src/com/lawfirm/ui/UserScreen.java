package com.lawfirm.ui;

import com.lawfirm.model.*;

/** Administrator-only user management. */
public class UserScreen extends Screen {
    public UserScreen(AppContext ctx) { super(ctx); }
    @Override public String title() { return "Users"; }

    @Override public void run() {
        String c;
        while (!(c = menu("List users", "Add a user", "Change a role", "Deactivate or reactivate")).equals("0")) {
            switch (c) {
                case "1": io.guard(() -> ctx.users.list().forEach(u -> io.say(String.format("  %-8s %-24s %-28s %-14s %s",
                        u.getId(), Fmt.clip(u.getFullName(), 24), Fmt.clip(u.getEmail(), 28), u.getRole(), u.isActive() ? "" : "[deactivated]")))); break;
                case "2": io.guard(() -> {
                    String name = io.ask("Full name"), email = io.ask("Email");
                    Role role = io.choose("Role", Role.values(), false);
                    User u = ctx.users.create(role, name, email, io.askSecret("Temporary password (8+ characters)"));
                    io.ok("User " + u.getId() + " created as " + u.getRole() + ".");
                }); break;
                case "3": io.guard(() -> {
                    String id = io.ask("User ID");
                    Role role = io.choose("New role", Role.values(), false);
                    if (io.confirm("Change role to " + role)) { ctx.users.changeRole(id, role); io.ok("Role updated."); }
                }); break;
                case "4": io.guard(() -> {
                    User u = ctx.store.users.get(io.ask("User ID"));
                    boolean to = !u.isActive();
                    if (io.confirm((to ? "Reactivate " : "Deactivate ") + u.getFullName())) { ctx.users.setActive(u.getId(), to); io.ok("Access updated."); }
                }); break;
                default: io.warn("Choose one of the listed numbers.");
            }
        }
    }
}
