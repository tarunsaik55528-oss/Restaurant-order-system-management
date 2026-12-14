package com.restaurant.model;

import com.restaurant.util.ValidationUtil;

/**
 * Base model class representing a User in the system.
 * Demonstrates: Classes, Encapsulation, Methods, Objects
 * All authentication-related fields and methods are here.
 *
 * Required fields per syllabus:
 * private int userId;
 * private String name;
 * private String email;
 * private String passwordHash;
 * private String role;
 * private boolean active;
 * private String phone;
 * private String address;
 */
public class User {

    private int userId;
    private String name;
    private String email;
    private String passwordHash;
    private String role;
    private boolean active;
    private String phone;
    private String address;

    // Default constructor
    public User() {
    }

    // Parameterized constructor
    public User(int userId, String name, String email, String passwordHash, String role, boolean active) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = active;
    }

    // GETTERS (Encapsulation - all fields are private)
    public int getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    // SETTERS (Encapsulation with validation)
    public void setUserId(int userId) {
        this.userId = userId;
    }

    /**
     * Validates and sets the name. Name cannot be empty.
     */
    public void setName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
    }

    /**
     * Validates and sets the email. Must have valid format.
     */
    public void setEmail(String email) {
        if (email != null && ValidationUtil.isValidEmail(email)) {
            this.email = email.trim().toLowerCase();
        }
    }

    /**
     * Sets the password hash. Password should be hashed before calling this.
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Validates and sets the role. Only allowed roles: CUSTOMER, ADMIN, KITCHEN
     */
    public void setRole(String role) {
        if (role != null) {
            role = role.trim().toUpperCase();
            if (role.equals("CUSTOMER") || role.equals("ADMIN") || role.equals("KITCHEN")) {
                this.role = role;
            }
        }
    }

    /**
     * Validates and sets the active status.
     */
    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Check if the user has a specific role.
     * Demonstrates: Method with conditional logic for role checks
     */
    public boolean hasRole(String role) {
        if (role == null) {
            return false;
        }
        return role.trim().equalsIgnoreCase(this.role);
    }

    /**
     * Get formatted user role.
     * Demonstrates: Method returning formatted string
     */
    public String getRoleFormatted() {
        if (role != null) {
            return role.toUpperCase();
        }
        return "UNKNOWN";
    }

    /**
     * Get phone number.
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Set phone number.
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * Get address.
     */
    public String getAddress() {
        return address;
    }

    /**
     * Set address.
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * Get username for demo authentication.
     * Demonstrates: Getter for username field
     */
    public String getUsername() {
        return email;
    }

    /**
     * Get raw password for demo authentication.
     * Demonstrates: Getter for demo password field
     * In production, use PasswordUtil.verifyPassword() with passwordHash
     */
    public String getPassword() {
        return passwordHash;
    }

    /**
     * Get user summary for display (does NOT include password or hash).
     * Demonstrates: Method returning sanitized data for frontend
     */
    public String getUserSummary() {
        return "User: " + name + " (" + role + ")";
    }

    @Override
    public String toString() {
        return "User{" +
                "userId=" + userId +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", role='" + role + '\'' +
                ", active=" + active +
                ", phone='" + phone + '\'' +
                ", address='" + address + '\'' +
                '}';
    }
}