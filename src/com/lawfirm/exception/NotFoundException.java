package com.lawfirm.exception;

/** Thrown when a record with the requested id does not exist. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, String id) { super(what + " " + id + " was not found."); }
}
