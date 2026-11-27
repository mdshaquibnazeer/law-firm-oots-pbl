package com.lawfirm.ui;

import com.lawfirm.exception.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;

/** Console input and output helpers. */
public class Io {
    /** An action that may throw; lets guard() handle every failure the same way. */
    public interface Action { void run() throws Exception; }

    private final Scanner in = new Scanner(System.in);
    private static final int PAGE = 10;

    public void line() { System.out.println("-".repeat(70)); }
    public void title(String t) { System.out.println(); line(); System.out.println(" " + t.toUpperCase()); line(); }
    public void say(String s) { System.out.println(s); }
    public void ok(String s) { System.out.println("  [OK] " + s); }
    public void warn(String s) { System.out.println("  [!] " + s); }

    public String ask(String label) {
        System.out.print(label + ": ");
        if (!in.hasNextLine()) throw new IllegalStateException("Input ended.");
        return in.nextLine().trim();
    }
    public String askOptional(String label) { return ask(label + " (optional)"); }
    /** For edits: pressing Enter keeps the current value. */
    public String askKeep(String label, String current) {
        String v = ask(label + " [" + (current == null ? "" : current) + "]");
        return v.isEmpty() ? current : v;
    }
    public char[] askSecret(String label) {
        java.io.Console c = System.console();
        if (c != null) return c.readPassword(label + ": ");
        return ask(label + " (typing is visible in this terminal)").toCharArray();
    }
    public boolean confirm(String question) { return ask(question + " (y/n)").toLowerCase().startsWith("y"); }

    public LocalDate askDate(String label, boolean required) {
        String v = required ? ask(label + " (yyyy-mm-dd)") : askOptional(label + " (yyyy-mm-dd)");
        if (v.isEmpty()) { if (required) throw new ValidationException(label + " is required."); return null; }
        try { return LocalDate.parse(v); } catch (DateTimeParseException e) { throw new ValidationException("Enter " + label.toLowerCase() + " as yyyy-mm-dd."); }
    }
    public LocalTime askTime(String label) {
        try { return LocalTime.parse(ask(label + " (hh:mm, 24-hour)")); }
        catch (DateTimeParseException e) { throw new ValidationException("Enter " + label.toLowerCase() + " as hh:mm, like 14:30."); }
    }

    public <E extends Enum<E>> E choose(String label, E[] options, boolean allowNone) {
        for (int i = 0; i < options.length; i++) System.out.println("   " + (i + 1) + ". " + options[i]);
        String v = ask(label + (allowNone ? " (Enter for none)" : ""));
        if (v.isEmpty() && allowNone) return null;
        try {
            int n = Integer.parseInt(v);
            if (n >= 1 && n <= options.length) return options[n - 1];
        } catch (NumberFormatException ignored) { /* falls through to the error below */ }
        throw new ValidationException("Choose a number from the list.");
    }

    /** Shows a page of rows; returns the item whose id the user types, or null to go back. */
    public <T> T pick(String heading, List<T> items, Function<T, String> row, Function<T, String> idOf) {
        if (items.isEmpty()) { say("  Nothing to show."); return null; }
        int page = 0, pages = (items.size() + PAGE - 1) / PAGE;
        while (true) {
            say(" " + heading + "  (page " + (page + 1) + "/" + pages + ", " + items.size() + " total)");
            for (int i = page * PAGE; i < Math.min(items.size(), (page + 1) * PAGE); i++) say("  " + row.apply(items.get(i)));
            String v = ask("Type an ID to open, n = next, p = previous, Enter = back");
            if (v.isEmpty()) return null;
            if (v.equalsIgnoreCase("n")) { if (page < pages - 1) page++; continue; }
            if (v.equalsIgnoreCase("p")) { if (page > 0) page--; continue; }
            for (T t : items) if (idOf.apply(t).equalsIgnoreCase(v)) return t;
            warn("No item on this list has that ID.");
        }
    }

    /** Runs an action and reports failures in plain language, never as a stack trace. */
    public void guard(Action action) {
        try { action.run(); }
        catch (ValidationException | NotFoundException | PermissionDeniedException e) { warn(e.getMessage()); }
        catch (IOException | UncheckedIOException e) { warn("A file operation failed. Check the path and try again."); }
        catch (IllegalStateException e) { throw e; }
        catch (Exception e) { warn("Something went wrong. Nothing was changed."); }
    }
}
