package com.lawfirm.exception;

/** Thrown when the signed-in user's role does not permit an operation. */
public class PermissionDeniedException extends RuntimeException {
    public PermissionDeniedException(String action) { super("Your role is not permitted to " + action + "."); }
}
