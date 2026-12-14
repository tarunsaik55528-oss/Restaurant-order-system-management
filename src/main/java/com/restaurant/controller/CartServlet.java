package com.restaurant.controller;

import com.restaurant.model.FoodItem;
import com.restaurant.service.CartService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet for Cart management operations.
 * Demonstrates: Controller pattern, handling cart requests,
 * communication with CartService, authentication enforcement.
 * Cart mutations require authenticated customer access.
 * Cart viewing is allowed for guests.
 */
public class CartServlet extends HttpServlet {

    private static final Logger logger = Logger.getLogger(CartServlet.class.getName());
    private CartService cartService;

    @Override
    public void init() throws ServletException {
        cartService = new CartService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");
        String contextPath = request.getContextPath();

        // Check authentication for cart operations
        HttpSession session = request.getSession(false);

        if ("calculate".equals(action)) {
            // Calculate totals - requires authentication
            if (session == null || session.getAttribute("loggedInUser") == null) {
                response.sendRedirect(contextPath + "/login.html?error=unauthenticated");
                return;
            }
        }

        // View cart - allowed for guests (cart may be empty or have items from current session)
        // Do NOT redirect unauthenticated guests away from viewing their cart

        try {
            if ("view".equals(action) || action == null) {
                // Display cart - guests can view, authenticated users get their session cart
                CartService cs = (CartService) session.getAttribute("cartService");
                if (cs == null) {
                    cs = new CartService();
                    session.setAttribute("cartService", cs);
                }
                request.setAttribute("cartService", cs);
                request.setAttribute("pageTitle", "Shopping Cart");
                request.getRequestDispatcher("/cart.html")
                        .forward(request, response);
            } else if ("calculate".equals(action)) {
                CartService cs = (CartService) session.getAttribute("cartService");
                if (cs == null) {
                    cs = new CartService();
                    double subtotal = cs.calculateSubtotal();
                    double tax = cs.calculateTax();
                    double grandTotal = cs.calculateGrandTotal();
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"subtotal\": " + String.format("%.2f", subtotal)
                            + ", \"tax\": " + String.format("%.2f", tax)
                            + ", \"grandTotal\": " + String.format("%.2f", grandTotal) + "}");
                } else {
                    double subtotal = cs.calculateSubtotal();
                    double tax = cs.calculateTax();
                    double grandTotal = cs.calculateGrandTotal();
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"subtotal\": " + String.format("%.2f", subtotal)
                            + ", \"tax\": " + String.format("%.2f", tax)
                            + ", \"grandTotal\": " + String.format("%.2f", grandTotal) + "}");
                }
            }

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error in CartServlet doGet", e);
            response.sendRedirect(contextPath + "/login.html?error=server_error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");
        String contextPath = request.getContextPath();

        // Check authentication - cart mutations require login
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            response.sendRedirect(contextPath + "/login.html?error=unauthenticated");
            return;
        }

        try {
            if ("add".equals(action)) {
                // Add item to cart
                String itemIdParam = request.getParameter("foodItemId");
                String quantityParam = request.getParameter("quantity");

                if (itemIdParam == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=missing_item_id");
                    return;
                }

                int foodItemId = Integer.parseInt(itemIdParam);
                FoodItem foodItem = menuServiceGetFoodItemById(foodItemId);
                if (foodItem == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=item_not_found");
                    return;
                }
                if (!foodItem.isOrderable()) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=item_unavailable");
                    return;
                }

                int quantity = 1;
                if (quantityParam != null) {
                    try {
                        quantity = Integer.parseInt(quantityParam);
                        if (quantity < 1 || quantity > 10) {
                            quantity = 1; // Default to 1 if invalid
                        }
                    } catch (NumberFormatException e) {
                        quantity = 1;
                    }
                }

                CartService cartService = (CartService) session.getAttribute("cartService");
                if (cartService == null) {
                    cartService = new CartService();
                    session.setAttribute("cartService", cartService);
                }

                boolean added = cartService.addItem(foodItem);
                if (added) {
                    session.setAttribute("cartService", cartService);
                    Integer cartCount = cartService.getItemCount();
                    session.setAttribute("cartCount", cartCount);
                    double grandTotal = cartService.calculateGrandTotal();
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "success=item_added"
                            + "&cartCount=" + cartCount
                            + "&grandTotal=" + String.format("%.2f", grandTotal));
                } else {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=cart_full");
                }

            } else if ("update".equals(action)) {
                // Update cart item quantity
                String itemIdParam = request.getParameter("foodItemId");
                String quantityParam = request.getParameter("quantity");

                if (itemIdParam == null || quantityParam == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=missing_parameters");
                    return;
                }

                int foodItemId = Integer.parseInt(itemIdParam);
                int quantity = Integer.parseInt(quantityParam);

                if (quantity < 1 || quantity > 10) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=invalid_quantity");
                    return;
                }

                FoodItem foodItem = menuServiceGetFoodItemById(foodItemId);
                if (foodItem == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=item_not_found");
                    return;
                }

                CartService cartService = (CartService) session.getAttribute("cartService");
                if (cartService == null) {
                    cartService = new CartService();
                    session.setAttribute("cartService", cartService);
                }

                boolean updated = cartService.updateQuantity(foodItem, quantity);
                if (updated) {
                    session.setAttribute("cartService", cartService);
                    Integer cartCount = cartService.getItemCount();
                    session.setAttribute("cartCount", cartCount);
                    double grandTotal = cartService.calculateGrandTotal();
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "success=quantity_updated"
                            + "&cartCount=" + cartCount
                            + "&grandTotal=" + String.format("%.2f", grandTotal));
                } else {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=update_failed");
                }

            } else if ("remove".equals(action)) {
                // Remove item from cart
                String itemIdParam = request.getParameter("foodItemId");

                if (itemIdParam == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=missing_item_id");
                    return;
                }

                int foodItemId = Integer.parseInt(itemIdParam);
                FoodItem foodItem = menuServiceGetFoodItemById(foodItemId);
                if (foodItem == null) {
                    response.sendRedirect(contextPath + "/cart.html?"
                            + "error=item_not_found");
                    return;
                }

                CartService cartService = (CartService) session.getAttribute("cartService");
                if (cartService == null) {
                    cartService = new CartService();
                    session.setAttribute("cartService", cartService);
                }

                cartService.removeItem(foodItem);
                session.setAttribute("cartService", cartService);
                Integer cartCount = cartService.getItemCount();
                session.setAttribute("cartCount", cartCount);

                response.sendRedirect(contextPath + "/cart.html?"
                        + "success=item_removed");

            } else if ("clear".equals(action)) {
                // Clear cart
                CartService cartService = (CartService) session.getAttribute("cartService");
                if (cartService == null) {
                    cartService = new CartService();
                    session.setAttribute("cartService", cartService);
                }
                cartService.clearCart();
                session.removeAttribute("cartCount");

                response.sendRedirect(contextPath + "/cart.html?"
                        + "success=cart_cleared");

            } else {
                response.sendRedirect(contextPath + "/cart.html?"
                        + "error=invalid_action");
            }

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error in CartServlet doPost", e);
            response.sendRedirect(contextPath + "/cart.html?"
                    + "error=server_error");
        }
    }

    // Helper method - should ideally use MenuService
    private FoodItem menuServiceGetFoodItemById(int foodItemId) {
        // Create a minimal MenuService to get the food item
        try {
            com.restaurant.service.MenuService ms = new com.restaurant.service.MenuService();
            return ms.getFoodItemById(foodItemId);
        } catch (Exception e) {
            return null;
        }
    }
}