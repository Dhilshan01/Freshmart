package com.freshmart.model;

/** A FreshMart staff member who manages products, stock and order progress. */
public class Administrator extends User {

    private final String username;

    public Administrator(String userId, String username, String fullName, String email,
                         String contactNumber, String password) {
        super(userId, fullName, email, contactNumber, password);
        this.username = username;
    }

    public String getUsername() { return username; }

    @Override
    public String getRole() {
        return "Administrator";
    }
}
