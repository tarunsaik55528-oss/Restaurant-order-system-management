package com.restaurant.controller;

import com.restaurant.model.User;
import com.restaurant.service.AuthenticationService;
import com.restaurant.service.DemoUserService;
import com.restaurant.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet handling user login.
 * Demonstrates: Controller pattern, authentication flow,
 * session management, role-based redirection.
 * Supports both real database authentication and file-based demo mode.
 */
public class LoginServlet extends HttpServlet {

    private static final Logger logger = Logger.getLogger(LoginServlet.class.getName());
    private AuthenticationService authService;
    private DemoUserService demoUserService;

    @Override
    public void init() throws ServletException {
        authService = new AuthenticationService();
        demoUserService = DemoUserService.getInstance();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Support both "email" and "username" parameters
        String username = request.getParameter("username");
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        // If username is provided but not email, treat it as email for lookup
        if (username != null && email == null) {
            email = username;
        }

        String contextPath = request.getContextPath();

        try {
            // Validate inputs
            if (email == null || email.trim().isEmpty()) {
                response.sendRedirect(contextPath + "/login.html?error=empty_email");
                return;
            }

            if (password == null || password.trim().isEmpty()) {
                response.sendRedirect(contextPath + "/login.html?error=empty_password");
                return;
            }

            // Validate email format
            if (!ValidationUtil.isValidEmail(email)) {
                response.sendRedirect(contextPath + "/login.html?error=invalid_email");
                return;
            }

            // Authenticate user - try demo mode first if enabled, then real service
            User authenticatedUser = null;

            if (DemoUserService.isDemoMode()) {
                // Demo mode: use file-based authentication
                logger.info("Attempting demo authentication for: " + email);
                authenticatedUser = demoUserService.getAuthenticatedUser(email.trim());
                if (authenticatedUser == null) {
                    authenticatedUser = demoUserService.findByUsername(email.trim());
                    if (authenticatedUser != null && !demoUserService.verifyPassword(email.trim(), password)) {
                        authenticatedUser = null; // Password doesn't match
                    }
                }
                logger.info("Demo auth result: " + (authenticatedUser != null ? "success" : "failed"));
            } else {
                // Real mode: use database authentication
                authenticatedUser = authService.authenticateUser(email.trim(), password);
                logger.info("Real auth result: " + (authenticatedUser != null ? "success" : "failed"));
            }

            if (authenticatedUser != null) {
                // Login successful - create session
                loginUser(request, response, authenticatedUser);
            } else {
                // Authentication failed - try specific error messages
                if (DemoUserService.isDemoMode()) {
                    // Demo mode: check if user exists but password wrong
                    if (demoUserService.findByUsername(email.trim()) != null) {
                        response.sendRedirect(contextPath + "/login.html?error=invalid_password");
                    } else {
                        response.sendRedirect(contextPath + "/login.html?error=unknown_user");
                    }
                } else {
                    if (authService.isEmailAvailable(email.trim())) {
                        // Email exists but password wrong
                        response.sendRedirect(contextPath + "/login.html?error=invalid_password");
                    } else {
                        // Email doesn't exist
                        response.sendRedirect(contextPath + "/login.html?error=unknown_user");
                    }
                }
            }

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error during login", e);
            response.sendRedirect(contextPath + "/login.html?error=server_error");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String error = request.getParameter("error");
        request.setAttribute("error", error);
        request.getRequestDispatcher("/login.html").forward(request, response);
    }

    /**
     * Log in the user and create session.
     */
    private void loginUser(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {

        // Create session
        HttpSession session = request.getSession(true);
        session.setAttribute("loggedInUser", user);
        session.setAttribute("userRole", user.getRole());

        // Set session timeout (30 minutes = 1800 seconds)
        session.setMaxInactiveInterval(30 * 60);

        // Log the login activity
        logger.info("User logged in: " + user.getName() + " (" + user.getRole() + ")");

        // Redirect based on role
        String redirectUrl;
        String role = user.getRole();
        switch (role) {
            case "ADMIN":
                redirectUrl = "admin/dashboard.html";
                break;
            case "KITCHEN":
                redirectUrl = "kitchen/dashboard.html";
                break;
            case "CUSTOMER":
            default:
                redirectUrl = "index.html";
        }
        response.sendRedirect(request.getContextPath() + redirectUrl);
    }
}