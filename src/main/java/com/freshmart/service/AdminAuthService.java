package com.freshmart.service;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.Administrator;

import java.util.HashMap;
import java.util.Map;

/** Holds the administrator accounts (keyed by username) and checks admin logins. */
public class AdminAuthService {

    private final Map<String, Administrator> adminsByUsername = new HashMap<>();

    public void addAdministrator(Administrator admin) {
        adminsByUsername.put(admin.getUsername().toLowerCase(), admin);
    }

    public Administrator login(String username, String password) {
        Administrator admin = username == null ? null : adminsByUsername.get(username.trim().toLowerCase());
        if (admin == null || !admin.checkPassword(password == null ? "" : password)) {
            throw new ValidationException("Incorrect username or password.");
        }
        return admin;
    }
}
