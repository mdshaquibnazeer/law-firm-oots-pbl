package com.lawfirm.exception;

/** Thrown when user input breaks a business rule (missing field, bad format, invalid relationship). */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) { super(message); }
}
