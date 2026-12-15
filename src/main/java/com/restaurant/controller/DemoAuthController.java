package com.restaurant.controller;

import com.restaurant.model.User;
import com.restaurant.service.DemoUserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Demo Authentication Controller.
 * Dedicated file-based authentication flow for demo/demo-mode testing.
 *
 * Design contract:
 *   - Uses ONLY DemoUserService / demousers.json for authentication.
 *   - Does NOT import or call UserDAO, AuthenticationService, DatabaseConnection
 *     or perform any SQL / MySQL query during login.
 *   - Never returns HTML from /demo-auth (JSON only, including errors).
 *   - Runs completely even when MySQL is unavailable.
 *
 * Architecture:
 *   login.html -> auth.js -> POST /demo-auth -> DemoAuthController -> DemoUserService -> demousers.json -> HttpSession -> dashboard
 */
public class DemoAuthController extends HttpServlet {

    private DemoUserService demoUserService;

    @Override
    public void init() throws ServletException {
        demoUserService = new DemoUserService();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || email.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"success\":false,\"message\":\"Email and password are required\"}");
            out.flush();
            return;
        }

        // Demo authentication ONLY - reads from demousers.json on the classpath.
        User demoUser = demoUserService.findByUsername(email.trim());

        if (demoUser != null
                && demoUser.getPasswordHash() != null
                && demoUser.getPasswordHash().equals(password)) {

            // Successful demo login - create normal HttpSession.
            // Session attributes match what AuthenticationFilter / RoleAuthorizationFilter expect:
            //   loggedInUser  -> User object (getName(), getRole(), getUserId())
            //   userRole      -> String role
            HttpSession session = request.getSession(true);
            session.setAttribute("loggedInUser", demoUser);
            session.setAttribute("userRole", demoUser.getRole());

            String role = demoUser.getRole();
            String redirectUrl = buildRedirectUrl(role);

            out.print("{\"success\":true,\"message\":\"Login successful\","
                    + "\"role\":\"" + role + "\","
                    + "\"name\":\"" + demoUser.getName() + "\","
                    + "\"userId\":" + demoUser.getUserId() + ","
                    + "\"redirectUrl\":\"" + redirectUrl + "\"}");
            out.flush();
            return;
        }

        // Invalid credentials - JSON failure only. No HTML, no stack trace, no fallback to SQL.
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        out.print("{\"success\":false,\"message\":\"Invalid email or password\"}");
        out.flush();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // GET: check session authentication status (for homepage auto-detection)
        HttpSession session = request.getSession(false);
        boolean authenticated = session != null && session.getAttribute("loggedInUser") != null;
        String role = session != null ? (String) session.getAttribute("userRole") : null;
        String name = session != null ? (String) session.getAttribute("name") : null;

        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        if (authenticated) {
            out.print("{\"authenticated\":true,\"user\":{\"name\":\"" + name + "\",\"email\":\"\"," + "\"role\":\"" + role + "\"}}");
        } else {
            out.print("{\"authenticated\":false}");
        }
        out.flush();
    }

    private String buildRedirectUrl(String role) {
        switch (role) {
            case "ADMIN":
                return "/admin/dashboard.html";
            case "KITCHEN":
                return "/kitchen/dashboard.html";
            case "CUSTOMER":
            default:
                return "/index.html";
        }
    }
}
