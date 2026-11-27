package com.lawfirm.service;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.*;
import com.lawfirm.store.DataStore;
import com.lawfirm.util.PasswordHasher;

public class AuthService extends BaseService {
    public AuthService(DataStore store, Session session) { super(store, session); }

    /** Public accessor for the current signed-in user. */
    public User currentUserPublic() { return currentUser(); }

    public boolean hasUsers() { return !store.users.all().isEmpty(); }

    /** First-run setup: the very first account is the Super Administrator. */
    public User createFirstAdministrator(String name, String email, char[] password) {
        if (hasUsers()) throw new ValidationException("Setup has already been completed.");
        checkPassword(password);
        User admin = User.create(Role.SUPER_ADMIN, store.users.nextId(), name, email, PasswordHasher.hash(password));
        store.users.save(admin);
        commit();
        return admin;
    }

    /** Register a new firm admin along with a new law firm. */
    public LawFirm registerFirm(String firmName, String address, String phone, String firmEmail,
                                 String specialization, String adminName, String adminEmail, char[] password) {
        checkPassword(password);
        String e = com.lawfirm.util.Validator.requiredEmail(adminEmail);
        if (!store.users.filter(u -> u.getEmail().equals(e)).isEmpty())
            throw new ValidationException("A user with this email already exists.");

        User firmAdmin = User.create(Role.FIRM_ADMIN, store.users.nextId(), adminName, e, PasswordHasher.hash(password));
        LawFirm firm = new LawFirm(store.firms.nextId(), firmName, address, phone, firmEmail, specialization, firmAdmin.getId());
        firmAdmin.setFirmId(firm.getId());
        store.users.save(firmAdmin);
        store.firms.save(firm);
        commit();
        return firm;
    }

    /** Register a lawyer under a specific firm (pending approval). */
    public User registerLawyer(String name, String email, char[] password, String firmId) {
        checkPassword(password);
        String e = com.lawfirm.util.Validator.requiredEmail(email);
        if (!store.users.filter(u -> u.getEmail().equals(e)).isEmpty())
            throw new ValidationException("A user with this email already exists.");

        LawFirm firm = store.firms.get(firmId);
        User lawyer = User.create(Role.LAWYER, store.users.nextId(), name, e, PasswordHasher.hash(password));
        lawyer.setFirmId(firmId);
        lawyer.setApproved(false); // needs firm admin approval
        store.users.save(lawyer);
        firm.addPendingLawyer(lawyer.getId());

        // Send notification to firm admin
        String adminId = firm.getAdminUserId();
        Notification notif = new Notification(store.notifications.nextId(), adminId, lawyer.getId(),
                Notification.NotifType.LAWYER_REGISTRATION,
                "New lawyer registration: " + name + " (" + e + ") is requesting to join your firm.",
                lawyer.getId());
        store.notifications.save(notif);

        commit();
        return lawyer;
    }

    /** Register a client account under a specific firm. */
    public User registerClient(String name, String email, char[] password, String firmId) {
        checkPassword(password);
        String e = com.lawfirm.util.Validator.requiredEmail(email);
        if (!store.users.filter(u -> u.getEmail().equals(e)).isEmpty())
            throw new ValidationException("A user with this email already exists.");

        User client = User.create(Role.CLIENT, store.users.nextId(), name, e, PasswordHasher.hash(password));
        client.setFirmId(firmId);
        store.users.save(client);
        commit();
        return client;
    }

    public User login(String email, char[] password) {
        String wanted = email == null ? "" : email.trim().toLowerCase();
        User user = store.users.filter(u -> u.getEmail().equals(wanted)).stream().findFirst().orElse(null);
        // One message for every failure so the screen does not reveal which emails exist.
        if (user == null || !user.isActive() || !PasswordHasher.verify(password, user.getPasswordHash()))
            throw new ValidationException("Email or password is incorrect.");
        if (!user.isApproved())
            throw new ValidationException("Your account is pending approval from the firm administrator.");
        session.setUser(user);
        return user;
    }

    public void logout() { session.setUser(null); }

    public void changePassword(char[] oldPassword, char[] newPassword) {
        User me = currentUser();
        if (!PasswordHasher.verify(oldPassword, me.getPasswordHash())) throw new ValidationException("Your current password is incorrect.");
        checkPassword(newPassword);
        me.setPasswordHash(PasswordHasher.hash(newPassword));
        commit();
    }

    /** Approve a pending lawyer registration. */
    public User approveLawyer(String lawyerId) {
        User admin = currentUser();
        User lawyer = store.users.get(lawyerId);
        if (lawyer.getRole() != Role.LAWYER)
            throw new ValidationException("This user is not a lawyer.");

        String firmId = admin.getFirmId();
        // Super admin can approve any
        if (admin.getRole() == Role.SUPER_ADMIN) {
            firmId = lawyer.getFirmId();
        }

        LawFirm firm = store.firms.get(firmId);
        if (!firm.getPendingLawyerIds().contains(lawyerId))
            throw new ValidationException("This lawyer has not requested to join your firm.");

        lawyer.setApproved(true);
        firm.removePendingLawyer(lawyerId);
        firm.addApprovedLawyer(lawyerId);
        commit();
        return lawyer;
    }

    /** Reject a pending lawyer registration. */
    public User rejectLawyer(String lawyerId) {
        User admin = currentUser();
        User lawyer = store.users.get(lawyerId);

        String firmId = admin.getFirmId();
        if (admin.getRole() == Role.SUPER_ADMIN) {
            firmId = lawyer.getFirmId();
        }

        LawFirm firm = store.firms.get(firmId);
        firm.removePendingLawyer(lawyerId);
        lawyer.setActive(false);
        commit();
        return lawyer;
    }

    public static void checkPassword(char[] password) {
        if (password == null || password.length < 8) throw new ValidationException("Use at least 8 characters for the password.");
    }
}
