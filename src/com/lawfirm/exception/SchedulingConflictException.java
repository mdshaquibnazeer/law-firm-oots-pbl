package com.lawfirm.exception;

import com.lawfirm.model.Appointment;
import java.util.List;

/** Checked exception: the caller must decide whether to accept or cancel an overlapping booking. */
public class SchedulingConflictException extends Exception {
    private final transient List<Appointment> conflicts;

    public SchedulingConflictException(List<Appointment> conflicts) {
        super("The lawyer already has " + conflicts.size() + " overlapping appointment(s).");
        this.conflicts = List.copyOf(conflicts);
    }
    public List<Appointment> getConflicts() { return conflicts; }
}
