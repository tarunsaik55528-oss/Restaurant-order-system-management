package com.restaurant.service;

import com.restaurant.model.User;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Demo authentication service that reads credentials from demousers.json.
 * Used when database is unavailable.
 * Does NOT modify or bypass the real UserDAO/AuthenticationService.
 * This is a completely separate authentication path.
 * Loads demousers.json as a classpath resource inside the WAR only.
 * NO filesystem fallback - strictly classpath resource.
 */
public class DemoUserService {

    private static final Logger logger = Logger.getLogger(DemoUserService.class.getName());
    private static final String DEMO_USERS_FILE = "demo/demousers.json";
    private static DemoUserService instance;

    // Public constructor
    public DemoUserService() {}

    /** Singleton access */
    public static DemoUserService getInstance() {
        if (instance == null) {
            instance = new DemoUserService();
        }
        return instance;
    }

    /**
     * Load demo users from demousers.json resource (classpath only).
     * The file must be packaged inside the WAR at WEB-INF/classes/demo/demousers.json
     * and accessed via getResourceAsStream. No filesystem fallback.
     */
    public List<User> loadDemoUsers() {
        List<User> users = new ArrayList<>();
        InputStream is = null;
        try {
            is = getClass().getClassLoader().getResourceAsStream("demo/demousers.json");
            if (is == null) {
                logger.warning("Could not find demousers.json on classpath");
                return users;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
                StringBuilder content = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                parseJsonUsers(content.toString(), users);
            }
        } catch (IOException e) {
            logger.log(Level.WARNING, "Failed to read demousers.json", e);
        } finally {
            if (is != null) {
                try { is.close(); } catch (IOException ignore) {}
            }
        }
        return users;
    }

    /** Simple JSON parser for the demousers.json format. */
    private void parseJsonUsers(String json, List<User> users) {
        // Remove outer braces and extract users array content
        String trimmed = json.trim();
        if (!trimmed.startsWith("{")) return;

        // Find "users": [ part
        int usersIdx = trimmed.indexOf("\"users\"");
        if (usersIdx < 0) return;

        int arrStart = trimmed.indexOf('[', usersIdx);
        if (arrStart < 0) return;

        int depth = 0;
        int arrEnd = arrStart;
        for (int i = arrStart; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == '[' || c == '{') depth++;
            else if (c == ']' || c == '}') {
                depth--;
                if (depth == 0) {
                    arrEnd = i;
                    break;
                }
            }
        }

        String arrayContent = trimmed.substring(arrStart + 1, arrEnd);
        // Split by "},{" pattern for each user object
        String[] userStrs = arrayContent.split("\\},\\s*\\{");
        for (String userStr : userStrs) {
            User user = new User();
            // Extract name
            user.setName(extractJsonString(userStr, "name"));
            // Extract email
            user.setEmail(extractJsonString(userStr, "email"));
            // Extract password
            String password = extractJsonString(userStr, "password");
            user.setPasswordHash(password);
            // Extract role
            user.setRole(extractJsonString(userStr, "role"));
            if (user.getName() != null && !user.getName().isEmpty()) {
                users.add(user);
            }
        }
    }

    private String extractJsonString(String json, String key) {
        String pattern = "\"" + key + "\"";
        int idx = json.indexOf(pattern);
        if (idx < 0) return null;
        int colonIdx = json.indexOf(':', idx + pattern.length());
        if (colonIdx < 0) return null;
        int valStart = json.indexOf('"', colonIdx);
        if (valStart < 0) return null;
        int valEnd = json.indexOf('"', valStart + 1);
        if (valEnd < 0) return null;
        return json.substring(valStart + 1, valEnd);
    }

    /**
     * Find a demo user by username/email.
     * Returns the matching User if credentials are valid, null otherwise.
     */
    public User findByUsername(String usernameOrEmail) {
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            return null;
        }

        String lookup = usernameOrEmail.trim().toLowerCase();
        List<User> users = loadDemoUsers();

        for (User user : users) {
            // Match by email (primary) or username
            String userEmail = user.getEmail() != null ? user.getEmail().trim().toLowerCase() : "";
            String userUsername = user.getUsername() != null ? user.getUsername().trim().toLowerCase() : "";

            // Check if lookup looks like an email address
            if (lookup.contains("@")) {
                if (userEmail.equals(lookup)) {
                    return user;
                }
            } else {
                // Username format
                if (userUsername.equals(lookup)) {
                    return user;
                }
            }
        }
        return null;
    }

    /**
     * Verify demo user password.
     * Returns true if password matches, false otherwise.
     * Note: Demo passwords are stored as-is (not hashed) for simplicity.
     */
    public boolean verifyPassword(String usernameOrEmail, String password) {
        User user = findByUsername(usernameOrEmail);
        if (user == null) {
            return false;
        }
        // Compare passwords directly (demo mode - no hashing needed)
        String storedPassword = user.getPasswordHash();
        if (storedPassword == null) {
            return false;
        }
        return storedPassword.equals(password);
    }

    /**
     * Get the authenticated demo user's information.
     * Returns a User object with name, username, and role set.
     * The rest of the application expects: user.getName(), user.getRole(), user.getUserId()
     */
    public User getAuthenticatedUser(String usernameOrEmail) {
        User user = findByUsername(usernameOrEmail);
        if (user != null) {
            // Return a User object with the demo user's info
            User authenticatedUser = new User();
            authenticatedUser.setName(user.getName());
            authenticatedUser.setRole(user.getRole());
            // Set a demo userId - the rest of the app will use this for session
            authenticatedUser.setUserId(demoUserId(user.getRole()));
            return authenticatedUser;
        }
        return null;
    }

    /**
     * Get a demo user ID based on role.
     * Maps roles to demo user IDs that the rest of the application can use.
     */
    private int demoUserId(String role) {
        switch (role) {
            case "CUSTOMER": return 1;
            case "ADMIN": return 2;
            case "KITCHEN": return 3;
            default: return 0;
        }
    }
}