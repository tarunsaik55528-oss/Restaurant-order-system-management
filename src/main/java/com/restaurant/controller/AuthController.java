package com.restaurant.controller;

import com.restaurant.model.User;
import com.restaurant.service.DemoUserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authentication Controller handling login, logout, and registration.
 * Demonstrates: Controller pattern, methods with business logic,
 * AJAX endpoints return JSON; direct browser navigation uses redirects.
 * Demo authentication ONLY - file-based from demousers.json.
 * No SQL/MySQL fallback - the application must be able to log in using
 * demo accounts even when the database is unavailable.
 * Database authentication code is preserved in the codebase for future use
 * but is NOT invoked for these demo login credentials.
 */
public class AuthController extends HttpServlet {

    private DemoUserService demoUserService;

    @Override
    public void init() throws ServletException {
        demoUserService = DemoUserService.getInstance();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");
        String contextPath = request.getContextPath();
        response.setContentType("application/json;charset=UTF-8");

        try {
            if (action == null) {
                action = "login";
            }

            switch (action) {
                case "login":
                    login(request, response);
                    break;
                case "register":
                    register(request, response);
                    break;
                case "logout":
                    logout(request, response);
                    break;
                default:
                    response.getWriter().print("{\"success\":false,\"message\":\"Invalid action\"}");
            }
        } catch (Exception e) {
            Logger.getLogger(AuthController.class.getName()).log(Level.SEVERE, "Error during " + action, e);
            response.getWriter().print("{\"success\":false,\"message\":\"Server error\"}");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String contextPath = request.getContextPath();

        if (action == null || action.equals("login")) {
            // Show login page
            request.getRequestDispatcher("/login.html").forward(request, response);
        } else if (action.equals("logout")) {
            try {
                logout(request, response);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            out.print("{\"success\":false,\"message\":\"Email and password required\"}");
            out.flush();
            return;
        }

        // Demo authentication ONLY - reads from demousers.json via classpath
        // No fallback to SQL/MySQL database authentication.
        // The website must be able to log in using demo accounts even when MySQL is unavailable.
        User demoUser = demoUserService.findByUsername(email);
        if (demoUser != null && demoUser.getPasswordHash() != null
                && demoUser.getPasswordHash().equals(password)) {
            // Demo login successful - create session
            HttpSession session = request.getSession(true);
            session.setAttribute("loggedInUser", demoUser);

            // Set role based on demo user's role
            String userRole;
            switch (demoUser.getRole()) {
                case "ADMIN":
                    userRole = "ADMIN";
                    break;
                case "KITCHEN":
                    userRole = "KITCHEN";
                    break;
                default:
                    userRole = "CUSTOMER";
            }
            session.setAttribute("userRole", userRole);

            // Build redirect URL based on role
            String redirectUrl;
            switch (userRole) {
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

            // Return JSON with redirect info for AJAX client
            out.print("{\"success\":true,\"message\":\"Login successful\",\"redirectUrl\":\"" + redirectUrl + "\",\"role\":\"" + demoUser.getRole() + "\",\"userId\":" + demoUser.getUserId() + "}");
            out.flush();
            return;
        }

        // Demo mode: invalid credentials - return JSON error (no SQL fallback)
        // The real UserDAO/MySQL path remains in the codebase for future use
        // but is NOT invoked for these demo login credentials.
        out.print("{\"success\":false,\"message\":\"Invalid credentials\"}");
        out.flush();
    }

    private void register(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String phone = request.getParameter("phone");
        String address = request.getParameter("address");

        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Validation
        if (name == null || name.isEmpty() || email == null || email.isEmpty()
                || password == null || password.isEmpty()) {
            out.print("{\"success\":false,\"message\":\"All fields required\"}");
            out.flush();
            return;
        }

        // Validate email format using Java regex
        if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            out.print("{\"success\":false,\"message\":\"Invalid email format\"}");
            out.flush();
            return;
        }

        // Demo mode: note that registration uses database code for completeness,
        // but demo login must work without any database. Registration in demo mode
        // will require manual user creation in demousers.json or database.
        out.print("{\"success\":false,\"message\":\"Registration not available in demo mode. Please use existing demo accounts.\"}");
        out.flush();
    }

    private void logout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        PrintWriter out = response.getWriter();
        out.print("{\"success\":true,\"message\":\"Logged out successfully\"}");
        out.flush();
    }
}