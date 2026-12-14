package com.restaurant.controller;

import com.restaurant.model.Customer;
import com.restaurant.model.User;
import com.restaurant.filter.AuthenticationFilter;
import com.restaurant.util.DatabaseConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;

/**
 * Authentication Controller handling login, logout, and registration.
 * Demonstrates: Controller pattern, methods with business logic,
 * shows PreparedStatement usage, role-based access.
 * AJAX endpoints return JSON; direct browser navigation uses redirects.
 */
public class AuthController extends HttpServlet {

    private com.restaurant.dao.UserDAO userDAO;

    @Override
    public void init() throws ServletException {
        userDAO = new com.restaurant.dao.UserDAO();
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

        // Authenticate user
        Customer customer = userDAO.login(email, password);

        if (customer != null) {
            // Login successful - create session
            HttpSession session = request.getSession(true);
            session.setAttribute("loggedInUser", customer);

            // Set role based on customer's role
            AuthenticationFilter.UserRole userRole;
            switch (customer.getRole()) {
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
            out.print("{\"success\":true,\"message\":\"Login successful\",\"redirectUrl\":\"" + redirectUrl + "\",\"role\":\"" + customer.getRole() + "\",\"userId\":" + customer.getUserId() + "}");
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