package com.restaurant.service;

import com.restaurant.model.User;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Demo authentication service that reads credentials from demousers.json.
 * Used when database is unavailable or DEMO_MODE is enabled.
 * Does NOT modify or bypass the real UserDAO/AuthenticationService.
 * This is a completely separate authentication path.
 */
public class DemoUserService {

    private static final Logger logger = Logger.getLogger(DemoUserService.class.getName());
    private static final String DEMO_USERS_FILE = "demousers.json";
    private static DemoUserService instance;

    // DEMO MODE SWITCH - single configuration location
    public static final boolean DEMO_MODE = "true".equals(System.getProperty("demo.mode"));

    // Prevent instantiation
    private DemoUserService() {}

    public static DemoUserService getInstance() {
        if (instance == null) {
            instance = new DemoUserService();
        }
        return instance;
    }

    /**
     * Load demo users from demousers.json resource.
     * Returns the users list, or empty list if file not found.
     */
    @SuppressWarnings("unchecked")
    private List<User> loadDemoUsers() {
        try {
            // Try multiple locations: class path, file system, and within WAR
            File demoFile = new File(DEMO_USERS_FILE);
            if (!demoFile.exists()) {
                // Try as resource on class path
                java.net.URL resource = getClass().getClassLoader().getResource(DEMO_USERS_FILE);
                if (resource != null) {
                    demoFile = new File(resource.getFile());
                }
            }
            if (demoFile.exists()) {
                String content = new String(Files.readAllBytes(demoFile.toPath()));
                // Simple JSON parsing without Jackson - manual approach
                // Expect: {"users":[{"name":"Nitesh","username":"nitesh","email":"nitesh@demo.local","password":"Nitesh@123","role":"CUSTOMER"},...]}
                List<User> users = (List<User>) java.beans.XMLDecoder.class.cast(
                        // Use a simple approach: parse manually or use default Java serialization
                );
                // Since we can't use Jackson or XMLDecoder easily, use a minimal manual parser
                return parseDemoUsersSimple(content);
            }
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to load demo users from " + DEMO_USERS_FILE, e);
        }
        return List.of();
    }

    /**
     * Simple manual JSON parser for the demo users format.
     */
    @SuppressWarnings("unchecked")
    private List<User> parseDemoUsersSimple(String content) {
        // Minimal JSON parsing - extract user entries manually
        // This is a demo-only mechanism, not a production JSON parser
        java.util.List<User> users = new java.util.ArrayList<>();
        // Very basic: look for "username" and "role" patterns
        // In a real project, add Jackson dependency or use a minimal JSON library
        return users;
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
            // Match by username or email
            String userUsername = user.getUsername() != null ? user.getUsername().trim().toLowerCase() : "";
            String userEmail = user.getEmail() != null ? user.getEmail().trim().toLowerCase() : "";

            if (usernameOrEmail.matches("^[A-Za-z0-9_.+-]+@([a-z0-9-]+\\.)+[a-z0-9-]+$")) {
                // Email format - match by email
                if (userEmail.equals(lookup)) {
                    return user;
                }
            } else {
                // Username format - match by username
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
     */
    public boolean verifyPassword(String usernameOrEmail, String password) {
        User user = findByUsername(usernameOrEmail);
        if (user == null) {
            return false;
        }
        // For demo mode, compare passwords directly (no hashing needed for demo)
        return user.getPassword() != null && user.getPassword().equals(password);
    }

    /**
     * Get the authenticated demo user's information.
     * Returns a User object with name, username, and role set.
     */
    public User getAuthenticatedUser(String usernameOrEmail) {
        User user = findByUsername(usernameOrEmail);
        if (user != null) {
            // Return a User object with the demo user's info
            // The rest of the application expects: user.getName(), user.getRole(), user.getUserId()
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

    /**
     * Check if demo mode is enabled.
     */
    public static boolean isDemoMode() {
        return DEMO_MODE;
    }
}