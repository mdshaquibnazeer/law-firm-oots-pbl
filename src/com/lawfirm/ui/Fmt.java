package com.lawfirm.ui;

import com.lawfirm.model.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

/** Small formatting helpers for screens. */
public final class Fmt {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private Fmt() { }

    public static String date(LocalDate d) { return d == null ? "-" : d.format(DATE); }
    public static String when(LocalDateTime t) { return t.format(DATE) + " " + t.format(TIME); }
    public static String range(Appointment a) { return a.getStart().format(DATE) + " " + a.getStart().format(TIME) + "-" + a.getEnd().format(TIME); }
    public static String clip(String s, int n) { s = s == null ? "-" : s; return s.length() <= n ? s : s.substring(0, n - 1) + "~"; }
    public static String size(long b) { return b < 1024 ? b + " B" : b < 1048576 ? b / 1024 + " KB" : String.format("%.1f MB", b / 1048576.0); }
    public static String val(String s) { return s == null || s.isBlank() ? "-" : s; }
}
