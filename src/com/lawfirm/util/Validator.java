package com.lawfirm.util;

import com.lawfirm.exception.ValidationException;
import java.util.regex.Pattern;

/** Central input rules, reused by every model class. */
public final class Validator {
    private static final Pattern PHONE = Pattern.compile("^[+]?[0-9 ()-]{7,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validator() { }

    public static String required(String value, String field, int min, int max) {
        String v = value == null ? "" : value.trim();
        if (v.length() < min) throw new ValidationException(field + " is required" + (min > 1 ? " (at least " + min + " characters)" : "") + ".");
        if (v.length() > max) throw new ValidationException(field + " must be " + max + " characters or fewer.");
        return v;
    }

    public static String optional(String value, String field, int max) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        if (v.length() > max) throw new ValidationException(field + " must be " + max + " characters or fewer.");
        return v;
    }

    public static String phone(String value) {
        String v = required(value, "Phone", 1, 20);
        if (!PHONE.matcher(v).matches()) throw new ValidationException("Phone must have 7-20 digits; spaces, +, - and brackets are allowed.");
        return v;
    }

    public static String email(String value) {
        String v = optional(value, "Email", 120);
        if (v != null && !EMAIL.matcher(v).matches()) throw new ValidationException("Enter a valid email address, like name@example.com.");
        return v;
    }

    public static String requiredEmail(String value) {
        String v = email(value);
        if (v == null) throw new ValidationException("Email is required.");
        return v.toLowerCase();
    }
}
