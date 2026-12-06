package com.diu.portal.model;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Abstract parent class for all users in the University Management System.
 * Demonstrates: Abstraction, Encapsulation, Method Overloading, and Salted SHA-256 Password Handling.
 */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String HASH_PREFIX = "SHA256$";

    // ---- Private fields (Encapsulation) ----
    private String userId;
    private String name;
    private String username;
    private String password;
    private String email;
    private boolean mustChangePassword;
    private String phoneNumber;
    private String profileImagePath;
    private String personalNotes;

    // ---- Constructors ----

    /** Default constructor */
    public User() {
    }

    /** Parameterized constructor */
    public User(String userId, String name, String username, String password, String email) {
        this.userId = userId;
        this.name = name;
        this.username = username;
        setPassword(password);
        this.email = email;
    }

    // ---- Abstract methods (Abstraction) ----

    /**
     * Returns the role of this user (e.g. "Admin", "Faculty", "Student").
     */
    public abstract String getRole();

    /**
     * Returns a summary string for the user's dashboard.
     */
    public abstract String getDashboardInfo();

    // ---- Authentication & Secure Password Handling ----

    /**
     * Validates login credentials using constant-time salted SHA-256 verification
     * (with fallback for legacy plaintext records).
     */
    public boolean authenticate(String username, String password) {
        if (this.username == null || this.password == null || username == null || password == null) {
            return false;
        }
        return this.username.equals(username) && verifyPassword(password, this.password);
    }

    /**
     * Hashes a plaintext password using a 16-byte random salt and SHA-256.
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) return null;
        if (plainPassword.startsWith(HASH_PREFIX)) return plainPassword;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String hashHex = sha256Hex(saltHex + ":" + plainPassword);
        return HASH_PREFIX + saltHex + "$" + hashHex;
    }

    /**
     * Verifies a plaintext password against a stored salted SHA-256 hash or legacy string.
     */
    public static boolean verifyPassword(String plainPassword, String storedPassword) {
        if (plainPassword == null || storedPassword == null) return false;
        if (storedPassword.startsWith(HASH_PREFIX)) {
            String[] parts = storedPassword.split("\\$");
            if (parts.length != 3) return false;
            String expectedHex = sha256Hex(parts[1] + ":" + plainPassword);
            return MessageDigest.isEqual(
                    expectedHex.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8));
        }
        return storedPassword.equals(plainPassword);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /**
     * Display method — overridden by subclasses (Polymorphism).
     */
    public String displayInfo() {
        return "User: " + name + " (" + getRole() + ")";
    }

    // ---- Method Overloading: search by different criteria ----

    /** Search by keyword (case-insensitive partial match) */
    public boolean matchesSearch(String keyword) {
        if (keyword == null || keyword.isEmpty()) return true;
        String lower = keyword.toLowerCase();
        return (name != null && name.toLowerCase().contains(lower))
                || (userId != null && userId.toLowerCase().contains(lower))
                || (username != null && username.toLowerCase().contains(lower))
                || (email != null && email.toLowerCase().contains(lower));
    }

    /** Search by keyword and role */
    public boolean matchesSearch(String keyword, String role) {
        return matchesSearch(keyword) && getRole().equalsIgnoreCase(role);
    }

    /** Validates optional/non-empty email format */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) return true;
        return email.trim().matches("^[\\w.%+-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");
    }

    /** Validates optional/non-empty international or local phone number format */
    public static boolean isValidPhoneNumber(String phone) {
        if (phone == null || phone.trim().isEmpty()) return true;
        String clean = phone.trim();
        if (!clean.matches("^[+]?[0-9\\s\\-().]{7,20}$")) return false;
        long digits = clean.chars().filter(Character::isDigit).count();
        return digits >= 7 && digits <= 15;
    }

    // ---- Getters and Setters (Encapsulation) ----

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = hashPassword(password);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public String getPhoneNumber() {
        return phoneNumber != null ? phoneNumber.trim() : "";
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
    }

    public String getProfileImagePath() {
        return profileImagePath != null ? profileImagePath.trim() : "";
    }

    public void setProfileImagePath(String profileImagePath) {
        this.profileImagePath = profileImagePath != null ? profileImagePath.trim() : "";
    }

    public String getPersonalNotes() {
        return personalNotes != null ? personalNotes.trim() : "";
    }

    public void setPersonalNotes(String personalNotes) {
        this.personalNotes = personalNotes != null ? personalNotes.trim() : "";
    }

    @Override
    public String toString() {
        return getRole() + " [ID=" + userId + ", Name=" + name + ", Username=" + username + "]";
    }
}
