package com.restaurant.filter;

import com.restaurant.model.User;
import com.restaurant.filter.AuthenticationFilter.UserRole;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authentication Filter for role-based access control.
 * Demonstrates: Filter pattern, encapsulation, methods with validation logic.
 * Protects API endpoints and web pages based on user roles.
 * Unauthenticated users receive 401, unauthorized receive 403.
 * Demo endpoints (/demo-*) are publicly accessible for guest browsing.
 */
public class AuthenticationFilter implements Filter {

    private static final Logger logger = Logger.getLogger(AuthenticationFilter.class.getName());

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Initialization code
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain filterChain) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        HttpSession session = request.getSession(false);

        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String method = request.getMethod();

        // Determine if this is an API request or HTML page request
        boolean isApiRequest = requestUri.startsWith("/api/");
        boolean isHtmlPage = !isApiRequest;

        // Check if the user is logged in
        User loggedInUser = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
        String userRole = (loggedInUser != null) ? loggedInUser.getRole() : null;

        // ==========================================
        // 1. AUTHENTICATION CHECK
        // ==========================================
        if (loggedInUser == null) {
            // User is not logged in

            if (isApiRequest) {
                // API request without login - return 401 Unauthorized
                // Allow demo-auth endpoint and all /demo paths for guest browsing
                // (demo data is file-based, no DB required)
                if (requestUri.contains("/demo-auth") || requestUri.contains("/demo/")) {
                    filterChain.doFilter(servletRequest, servletResponse);
                    return;
                }
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                String errorJson = "{\"success\": false, \"message\": \"Unauthenticated\"}";
                response.getWriter().write(errorJson);
                return;
            } else {
                // HTML page without login - redirect to login
                // Public paths that don't require authentication
                // Allow all /demo paths for guest browsing (demo data is file-based, no DB required)
                boolean isPublicPath = requestUri.equals(contextPath + "/")
                        || requestUri.equals(contextPath + "/index.html")
                        || requestUri.equals("/index.html")
                        || requestUri.equals(contextPath + "/login.html")
                        || requestUri.equals("/login.html")
                        || requestUri.equals(contextPath + "/register.html")
                        || requestUri.equals("/register.html")
                        || requestUri.equals(contextPath + "/menu.html")
                        || requestUri.equals("/menu.html")
                        || requestUri.equals(contextPath + "/cart.html")
                        || requestUri.equals("/cart.html")
                        || requestUri.startsWith(contextPath + "/css/")
                        || requestUri.startsWith("/css/")
                        || requestUri.startsWith(contextPath + "/js/")
                        || requestUri.startsWith("/js/")
                        || requestUri.startsWith(contextPath + "/images/")
                        || requestUri.startsWith("/images/")
                        || requestUri.startsWith(contextPath + "/categories")
                        || requestUri.startsWith("/categories")
                        || requestUri.startsWith(contextPath + "/menu")
                        || requestUri.startsWith("/menu")
                        || requestUri.startsWith(contextPath + "/cart")
                        || requestUri.startsWith("/cart")
                        || requestUri.contains("/demo-auth")
                        || requestUri.contains("/demo/categories")
                        || requestUri.contains("/demo/menu")
                        || requestUri.contains("/demo/cart")
                        || requestUri.contains("/demo/orders");

                if (!isPublicPath) {
                    response.sendRedirect(contextPath + "/login.html?error=unauthenticated");
                    return;
                }
            }
        }

        // ==========================================
        // 2. ROLE-BASED AUTHORIZATION CHECK
        // ==========================================
        if (loggedInUser != null && userRole != null) {
            // User is logged in - check role authorization

            // Protect admin endpoints - only ADMIN and KITCHEN (supervisory)
            if (requestUri.startsWith("/admin/") || requestUri.contains("/api/admin")) {
                if (!"ADMIN".equals(userRole) && !"KITCHEN".equals(userRole)) {
                    if (isApiRequest) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        String errorJson = "{\"success\": false, \"message\": \"Admin access denied\"}";
                        response.getWriter().write(errorJson);
                    } else {
                        response.sendRedirect(contextPath + "/login.html?error=admin_access_denied");
                    }
                    return;
                }
            }

            // Protect kitchen endpoints - only KITCHEN and ADMIN
            if (requestUri.startsWith("/kitchen/") || requestUri.contains("/api/kitchen")) {
                if (!userRole.equals("KITCHEN") && !userRole.equals("ADMIN")) {
                    if (isApiRequest) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        String errorJson = "{\"success\": false, \"message\": \"Kitchen access denied\"}";
                        response.getWriter().write(errorJson);
                    } else {
                        response.sendRedirect(contextPath + "/login.html?error=kitchen_access_denied");
                    }
                    return;
                }
            }

            // Protect customer endpoints - only CUSTOMER, ADMIN, KITCHEN can view
            // (ADMIN/KITCHEN might want to view customer area for demo purposes)
            if (requestUri.startsWith("/customer/") || requestUri.contains("/api/cart")) {
                // Allow all roles to access - customer area is visible to all in demo
                // In production, would restrict to CUSTOMER only
            }
        }

        // ==========================================
        // 3. CONTINUE FILTER CHAIN
        // ==========================================
        filterChain.doFilter(servletRequest, servletResponse);
    }

    @Override
    public void destroy() {
        // Cleanup code
    }

    /**
     * Enum for user roles.
     * Demonstrates: Enum usage with encapsulation
     */
    public enum UserRole {
        CUSTOMER,
        ADMIN,
        KITCHEN
    }
}