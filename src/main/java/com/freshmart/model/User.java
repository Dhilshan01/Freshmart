package com.freshmart.model;

import com.freshmart.util.PasswordHasher;

/**
 * Abstract base for everyone who can log in to FreshMart.
 * Holds the details shared by customers and administrators and hides the
 * password behind a hash so no class can read it back in plain text.
 */
public abstract class User {

    private final String userId;
    private String fullName;
    private String email;
    private String contactNumber;
    private String passwordHash;

    protected User(String userId, String fullName, String email, String contactNumber, String password) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.contactNumber = contactNumber;
        this.passwordHash = PasswordHasher.hash(password);
    }

    /** Role name shown in menus and welcome messages; each subclass answers differently. */
    public abstract String getRole();

    /** Checks a typed password against the stored hash. */
    public boolean checkPassword(String password) {
        return passwordHash.equals(PasswordHasher.hash(password));
    }

    public void changePassword(String newPassword) {
        this.passwordHash = PasswordHasher.hash(newPassword);
    }

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getContactNumber() { return contactNumber; }

    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setEmail(String email) { this.email = email; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    @Override
    public String toString() {
        return getRole() + " " + fullName + " (" + userId + ")";
    }
}
