package com.lawfirm.service;

import com.lawfirm.exception.SchedulingConflictException;
import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AppointmentService extends BaseService {
    public AppointmentService(DataStore store, Session session) { super(store, session); }

    /** Throws SchedulingConflictException unless allowConflict is true (the caller asked to proceed anyway). */
    public Appointment schedule(String clientId, String caseId, String lawyerId, String title, AppointmentType type,
                                LocalDateTime start, LocalDateTime end, String location, String notes, boolean allowConflict)
            throws SchedulingConflictException {
        currentUser();
        Client client = store.clients.get(clientId);
        if (client.isArchived()) throw new ValidationException("Appointments cannot be added to an archived client.");
        checkLinks(client.getId(), caseId, lawyerId);
        Appointment a = new Appointment(store.appointments.nextId(), client.getId(), caseId, lawyerId, title, type, start, end, location, notes);
        if (!allowConflict) checkConflicts(a, null);
        store.appointments.save(a);
        commit();
        return a;
    }

    /** Edits an appointment (including rescheduling). A changed time marks it as Rescheduled. */
    public void reschedule(String id, String caseId, String lawyerId, String title, AppointmentType type,
                           LocalDateTime start, LocalDateTime end, String location, String notes, boolean allowConflict)
            throws SchedulingConflictException {
        currentUser();
        Appointment a = store.appointments.get(id);
        if (!a.isActive()) throw new ValidationException("Only scheduled appointments can be changed.");
        checkLinks(a.getClientId(), caseId, lawyerId);
        boolean moved = !a.getStart().equals(start) || !a.getEnd().equals(end);
        Appointment probe = new Appointment(a.getId(), a.getClientId(), caseId, lawyerId, title, type, start, end, location, notes);
        if (!allowConflict) checkConflicts(probe, id);
        a.update(caseId, lawyerId, title, type, start, end, location, notes);
        if (moved) a.setStatus(AppointmentStatus.RESCHEDULED);
        commit();
    }

    public void complete(String id) { setStatus(id, AppointmentStatus.COMPLETED); }
    public void cancel(String id) { setStatus(id, AppointmentStatus.CANCELLED); }

    private void setStatus(String id, AppointmentStatus status) {
        currentUser();
        Appointment a = store.appointments.get(id);
        if (!a.isActive()) throw new ValidationException("This appointment is already " + a.getStatus().getLabel().toLowerCase() + ".");
        a.setStatus(status);
        commit();
    }

    public Appointment get(String id) { currentUser(); return store.appointments.get(id); }

    public List<Appointment> upcoming(int limit) {
        currentUser();
        LocalDateTime now = LocalDateTime.now();
        return store.appointments.filter(a -> a.isActive() && a.getEnd().isAfter(now)).stream()
            .sorted(Comparator.comparing(Appointment::getStart)).limit(limit).collect(Collectors.toList());
    }

    public List<Appointment> list(boolean upcomingOnly, AppointmentStatus status, String clientId) {
        currentUser();
        LocalDateTime now = LocalDateTime.now();
        return store.appointments.filter(a ->
                (!upcomingOnly || a.getEnd().isAfter(now)) && (status == null || a.getStatus() == status)
                && (clientId == null || a.getClientId().equals(clientId)))
            .stream().sorted(upcomingOnly ? Comparator.comparing(Appointment::getStart) : Comparator.comparing(Appointment::getStart).reversed())
            .collect(Collectors.toList());
    }

    public List<Appointment> forClient(String clientId) { return list(false, null, clientId); }
    public List<Appointment> forCase(String caseId) {
        currentUser();
        return store.appointments.filter(a -> caseId.equals(a.getCaseId())).stream()
            .sorted(Comparator.comparing(Appointment::getStart).reversed()).collect(Collectors.toList());
    }

    private void checkLinks(String clientId, String caseId, String lawyerId) {
        if (caseId != null && !store.cases.get(caseId).getClientId().equals(clientId))
            throw new ValidationException("That case does not belong to this client.");
        if (lawyerId != null && !store.users.get(lawyerId).isAssignable()) throw new ValidationException("Choose an active lawyer.");
    }

    private void checkConflicts(Appointment a, String exceptId) throws SchedulingConflictException {
        if (a.getLawyerId() == null) return;
        List<Appointment> clashes = store.appointments.filter(o -> o.isActive() && a.getLawyerId().equals(o.getLawyerId())
                && !o.getId().equals(exceptId) && o.overlaps(a.getStart(), a.getEnd()));
        if (!clashes.isEmpty()) throw new SchedulingConflictException(clashes);
    }
}
