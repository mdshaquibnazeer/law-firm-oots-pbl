package com.lawfirm.ui;

/** Every menu is a Screen; the main menu treats them all the same way (polymorphism). */
public abstract class Screen {
    protected final AppContext ctx;
    protected final Io io;

    protected Screen(AppContext ctx) { this.ctx = ctx; this.io = ctx.io; }

    public abstract String title();
    public abstract void run();

    /** Shows a numbered menu and returns the choice, or "0" to go back. */
    protected String menu(String... options) {
        io.title(title());
        for (int i = 0; i < options.length; i++) io.say("  " + (i + 1) + ". " + options[i]);
        io.say("  0. Back");
        return io.ask("Choose");
    }
}
