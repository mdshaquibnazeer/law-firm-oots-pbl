package com.lawfirm.service;

import com.lawfirm.exception.ValidationException;
import com.lawfirm.model.Role;
import com.lawfirm.model.User;
import com.lawfirm.store.DataStore;
import com.lawfirm.util.PasswordHasher;
import java.util.Comparator;
import java.util.List;

/** User administration: administrators only. */
public class UserService extends BaseService {
    public UserService(DataStore store, Session session) { super(store, session); }

    public List<User> list() {
        requireAdmin();
        List<User> all = store.users.all();
        all.sort(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER));
        return all;
    }

    public List<User> assignable() { currentUser(); return store.users.filter(User::isAssignable); }

    public User create(Role role, String name, String email, char[] password) {
        requireAdmin();
        AuthService.checkPassword(password);
        String e = com.lawfirm.util.Validator.requiredEmail(email);
        if (!store.users.filter(u -> u.getEmail().equals(e)).isEmpty()) throw new ValidationException("A user with this email already exists.");
        User u = store.users.save(User.create(role, store.users.nextId(), name, e, PasswordHasher.hash(password)));
        commit();
        return u;
    }

    public void setActive(String id, boolean active) {
        requireAdmin();
        User target = store.users.get(id);
        if (target.getId().equals(currentUser().getId()) && !active) throw new ValidationException("You cannot deactivate your own account.");
        target.setActive(active);
        commit();
    }

    /** Changing a role replaces the object with one of the matching subclass, keeping name, email and password. */
    public User changeRole(String id, Role role) {
        requireAdmin();
        User old = store.users.get(id);
        if (old.getId().equals(currentUser().getId()) && role != Role.ADMINISTRATOR) throw new ValidationException("You cannot remove your own administrator role.");
        if (old.getRole() == role) return old;
        User replacement = User.create(role, old.getId(), old.getFullName(), old.getEmail(), old.getPasswordHash());
        replacement.setActive(old.isActive());
        store.users.save(replacement);
        commit();
        return replacement;
    }
}
