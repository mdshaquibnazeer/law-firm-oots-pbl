package com.lawfirm.service;

import com.lawfirm.model.User;

/** Holds the signed-in user for the running application. */
public class Session {
    private User user;
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public boolean isSignedIn() { return user != null; }
}
