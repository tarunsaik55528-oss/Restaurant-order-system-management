package com.restaurant.controller;

import com.restaurant.model.Customer;
import com.restaurant.model.User;
import com.restaurant.filter.AuthenticationFilter;
import com.restaurant.service.DemoUserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authentication Controller handling login, logout, and registration.
 * Demonstrates: Controller pattern, methods with business logic,
 * AJAX endpoints return JSON; direct browser navigation uses redirects.
 * Supports both DEMO_MODE (file-based) and REAL_MODE (database) authentication.
 */
public class AuthController extends HttpServlet {

    private com.restaurant.dao.UserDAO userDAO;
    private DemoUserService demoUserService;

    @Override
    public void init() throws ServletException {
        userDAO = new com.restaurant.dao.UserDAO();
        // Initialize demo user service - will be used when DEMO_MODE is enabled
        demoUserService = new DemoUserService();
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
                    PrintWriter out = response.getWriter();
                    out.print("{\"success\":false,\"message\":\"Invalid action\"}");
                    out.flush();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            PrintWriter out = response.getWriter();
            out.print("{\"success\":false,\"message\":\"Database error\"}");
            out.flush();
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
            throws SQLException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            out.print("{\"success\":false,\"message\":\"Email and password required\"}");
            out.flush();
            return;
        }

        // Try demo authentication first if DEMO_MODE is enabled
        if (DemoUserService.DEMO_MODE) {
            User demoUser = demoUserService.findByUsername(email);
            if (demoUser != null && demoUser.getPasswordHash() != null
                    && demoUser.getPasswordHash().equals(password)) {
                // Demo login successful - create session
                HttpSession session = request.getSession(true);
                session.setAttribute("loggedInUser", demoUser);

                // Set role based on demo user's role
                AuthenticationFilter.UserRole userRole;
                switch (demoUser.getRole()) {
                    case "ADMIN":
                        userRole = AuthenticationFilter.UserRole.ADMIN;
                        break;
                    case "KITCHEN":
                        userRole = AuthenticationFilter.UserRole.KITCHEN;
                        break;
                    default:
                        userRole = AuthenticationFilter.UserRole.CUSTOMER;
                }
                session.setAttribute("userRole", userRole);

                // Build redirect URL based on role
                String redirectUrl;
                switch (userRole) {
                    case ADMIN:
                        redirectUrl = "admin/dashboard.html";
                        break;
                    case KITCHEN:
                        redirectUrl = "kitchen/dashboard.html";
                        break;
                    case CUSTOMER:
                    default:
                        redirectUrl = "index.html";
                }

                // Return JSON with redirect info for AJAX client
                out.print("{\"success\":true,\"message\":\"Login successful\",\"redirectUrl\":\"" + redirectUrl + "\",\"role\":\"" + demoUser.getRole() + "\",\"userId\":" + demoUser.getUserId() + "}");
                out.flush();
                return;
            }
        }

        // Fall through to real database authentication
        // Authenticate user
        User user = userDAO.login(email, password);

        if (user != null) {
            // Login successful - create session
            HttpSession session = request.getSession(true);
            session.setAttribute("loggedInUser", user);

            // Set role based on user's role
            AuthenticationFilter.UserRole userRole;
            switch (user.getRole()) {
                case "ADMIN":
                    userRole = AuthenticationFilter.UserRole.ADMIN;
                    break;
                case "KITCHEN":
                    userRole = AuthenticationFilter.UserRole.KITCHEN;
                    break;
                default:
                    userRole = AuthenticationFilter.UserRole.CUSTOMER;
            }
            session.setAttribute("userRole", userRole);

            // Build redirect URL based on role
            String redirectUrl;
            switch (userRole) {
                case ADMIN:
                    redirectUrl = "admin/dashboard.html";
                    break;
                case KITCHEN:
                    redirectUrl = "kitchen/dashboard.html";
                    break;
                case CUSTOMER:
                default:
                    redirectUrl = "index.html";
            }

            // Return JSON with redirect info for AJAX client
            out.print("{\"success\":true,\"message\":\"Login successful\",\"redirectUrl\":\"" + redirectUrl + "\",\"role\":\"" + user.getRole() + "\",\"userId\":" + user.getUserId() + "}");
            out.flush();
        } else {
            // Login failed
            out.print("{\"success\":false,\"message\":\"Invalid credentials\"}");
            out.flush();
        }
    }

    private void register(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {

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

        // Validate password strength
        if (!com.restaurant.util.PasswordUtil.isPasswordStrong(password)) {
            out.print("{\"success\":false,\"message\":\"Password too weak\"}");
            out.flush();
            return;
        }

        // Hash the password
        String hashedPassword = com.restaurant.util.PasswordUtil.hashPassword(password);

        // Check for duplicate email
        User existingUser = userDAO.findByEmail(email);
        if (existingUser != null) {
            out.print("{\"success\":false,\"message\":\"Email already registered\"}");
            out.flush();
            return;
        }

        // Create new customer
        Customer newUser = new Customer();
        newUser.setName(name);
        newUser.setEmail(email);
        newUser.setPasswordHash(hashedPassword);
        newUser.setRole("CUSTOMER");
        newUser.setPhone(phone != null ? phone : "");
        newUser.setAddress(address != null ? address : "");
        newUser.setActive(true);

        // Save to database
        boolean registered = userDAO.createUser(newUser);

        if (registered) {
            // Auto-login after registration
            login(request, response);
        } else {
            out.print("{\"success\":false,\"message\":\"Registration failed\"}");
            out.flush();
        }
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