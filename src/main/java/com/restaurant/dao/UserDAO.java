package com.restaurant.dao;

import com.restaurant.model.User;
import com.restaurant.model.Customer;
import com.restaurant.model.Admin;
import com.restaurant.model.KitchenStaff;
import com.restaurant.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for User operations.
 * Demonstrates: DAO pattern, PreparedStatement, methods with database operations.
 * All SQL uses PreparedStatement to prevent SQL injection.
 */
public class UserDAO {

    private static final Logger logger = Logger.getLogger(UserDAO.class.getName());

    private Connection connection;

    public UserDAO() {
        this.connection = DatabaseConnection.getConnection();
    }

    /**
     * Create a new user in the database.
     * Demonstrates: Method with INSERT, PreparedStatement, and role validation.
     * Only CUSTOMER role allowed for self-registration.
     */
    public boolean createUser(User user) {
        // Validate that only CUSTOMER role can self-register
        if (!user.getRole().equals("CUSTOMER")) {
            logger.warning("Non-CUSTOMER role attempted self-registration: " + user.getRole());
            return false;
        }

        String sql = "INSERT INTO users (name, email, password_hash, role, is_active, phone, address) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, user.getName());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPasswordHash());
            pstmt.setString(4, user.getRole());
            pstmt.setBoolean(5, user.isActive());
            pstmt.setString(6, user.getPhone());
            pstmt.setString(7, user.getAddress());

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                logger.info("User created successfully: " + user.getEmail());
                return true;
            }
            return false;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error creating user: " + e.getMessage(), e);
            // Check for duplicate email
            if (e.getErrorCode() == 1062) { // MySQL duplicate entry
                System.err.println("Duplicate email: " + user.getEmail());
            }
            return false;
        }
    }

    /**
     * Find user by email address.
     * Demonstrates: Method with SELECT and PreparedStatement
     */
    public User findByEmail(String email) {
        String sql = "SELECT user_id, name, email, password_hash, role, is_active, phone, address "
                + "FROM users WHERE email = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email.trim().toLowerCase());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return extractUserFromRs(rs);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error finding user by email: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Find user by user ID.
     * Demonstrates: Method with SELECT and PreparedStatement
     */
    public User findById(int userId) {
        String sql = "SELECT user_id, name, email, password_hash, role, is_active, phone, address "
                + "FROM users WHERE user_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return extractUserFromRs(rs);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error finding user by ID: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Check if email already exists in database.
     * Demonstrates: Method with SELECT and existence check
     */
    public boolean emailExists(String email) {
        User user = findByEmail(email);
        return user != null;
    }

    /**
     * Authenticate user by email and password.
     * Demonstrates: Method with SELECT, password verification, and user lookup.
     */
    public User login(String email, String password) {
        User user = findByEmail(email);
        if (user != null && com.restaurant.util.PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            return user;
        }
        return null;
    }

    /**
     * Update user active status.
     * Demonstrates: Method with UPDATE and PreparedStatement
     */
    public boolean updateUserStatus(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setBoolean(1, active);
            pstmt.setInt(2, userId);

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error updating user status: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Extract User object from ResultSet.
     * Helper method to avoid code duplication.
     */
    private User extractUserFromRs(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(rs.getString("role"));
        user.setActive(rs.getBoolean("is_active"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));
        return user;
    }

    /**
     * Get all users with a specific role.
     * Demonstrates: Method with SELECT and role filtering
     */
    public java.util.List<User> getUsersByRole(String role) {
        String sql = "SELECT user_id, name, email, password_hash, role, is_active FROM users WHERE role = ?";
        java.util.List<User> users = new java.util.ArrayList<>();

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, role);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    User user = extractUserFromRs(rs);
                    users.add(user);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error getting users by role: " + e.getMessage(), e);
        }
        return users;
    }

    /**
     * Close the database connection.
     * Demonstrates: Resource cleanup method
     */
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error closing connection: " + e.getMessage(), e);
        }
    }
}