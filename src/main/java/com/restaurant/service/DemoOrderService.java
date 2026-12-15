package com.restaurant.service;

import com.restaurant.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.*;
import java.io.*;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Demo order service for managing orders in HttpSession memory.
 * Completely file-based — no database connection required.
 * Orders persist for the running application session;
 * may reset on container restart (acceptable for demo mode).
 * Servlet-backed: maps to /demo/cart and /demo/orders endpoints.
 */
public class DemoOrderService extends HttpServlet {

    private final HttpSession session;
    private final ServletContext servletContext;

    // In-memory order storage keyed by order ID
    private final Map<String, DemoOrder> orders = new HashMap<>();
    private int nextOrderId = 1;

    public DemoOrderService() {
        // No-arg constructor for servlet instantiation
        this.session = null;
        this.servletContext = null;
    }

    public DemoOrderService(HttpSession session, ServletContext servletContext) {
        this.session = session;
        this.servletContext = servletContext;
        // Initialize from existing session orders if any
        if (session != null) {
            @SuppressWarnings("unchecked")
            Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
            if (storedOrders != null) {
                this.orders.putAll(storedOrders);
                // Rebuild nextOrderId from existing orders
                for (DemoOrder existing : this.orders.values()) {
                    if (existing.getOrderId() != null && existing.getOrderId().startsWith("ORD-")) {
                        try {
                            int idNum = Integer.parseInt(existing.getOrderId().substring(4));
                            if (idNum >= nextOrderId) nextOrderId = idNum + 1;
                        } catch (NumberFormatException e) {
                            // ignore
                        }
                    }
                }
            }
        }
    }

    // ==================================================================
    // Helper methods - defined before servlet methods
    // ==================================================================

    @SuppressWarnings("unchecked")
    public Map<String, DemoOrder> getOrders() {
        if (session != null) {
            @SuppressWarnings("unchecked")
            Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
            if (storedOrders != null) {
                return storedOrders;
            }
        }
        return orders;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Integer> getCart() {
        if (session != null) {
            return (Map<String, Integer>) session.getAttribute("cart");
        }
        return new HashMap<>();
    }

    public void setCart(Map<String, Integer> cart) {
        if (session != null) {
            session.setAttribute("cart", cart);
        }
    }

    @SuppressWarnings("unchecked")
    public List<DemoOrder> getAllOrders() {
        List<DemoOrder> result = new ArrayList<>(orders.values());
        if (session != null) {
            @SuppressWarnings("unchecked")
            Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
            if (storedOrders != null) {
                result.addAll(storedOrders.values());
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public DemoOrder getOrder(String orderId) {
        DemoOrder order = orders.get(orderId);
        if (order != null) return order;

        // Try session storage
        if (session != null) {
            @SuppressWarnings("unchecked")
            Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
            if (storedOrders != null) {
                order = storedOrders.get(orderId);
                if (order != null) return order;
            }
        }
        return null;
    }

    private double getTotalForOrder(String orderId) {
        DemoOrder order = getOrder(orderId);
        if (order != null) {
            return order.getTotal();
        }
        // Return 0 if order not found - cart was already cleared
        return 0;
    }

    // ==================================================================
    // Cart operations
    // ==================================================================

    @SuppressWarnings("unchecked")
    public void addToCart(String itemId, int quantity) {
        Map<String, Integer> cart = getCart();
        if (cart == null) cart = new HashMap<>();
        cart.merge(itemId, quantity, Integer::sum);
        setCart(cart);
    }

    @SuppressWarnings("unchecked")
    public void updateCartItem(String itemId, int quantity) {
        Map<String, Integer> cart = getCart();
        if (cart == null) {
            if (quantity <= 0) return;
            cart = new HashMap<>();
        }
        if (quantity <= 0) {
            cart.remove(itemId);
        } else {
            cart.put(itemId, quantity);
        }
        setCart(cart);
    }

    @SuppressWarnings("unchecked")
    public void removeFromCart(String itemId) {
        Map<String, Integer> cart = getCart();
        if (cart != null) {
            cart.remove(itemId);
            setCart(cart);
        }
    }

    public void clearCart() {
        if (session != null) {
            session.removeAttribute("cart");
        }
    }

    /**
     * Demo order data model
     */
    public static class DemoOrder {
        private String orderId;
        private User customer;
        private List<String> items;
        private List<Integer> quantities;
        private double total;
        private String orderDate;
        private String status;
        private String paymentStatus;
        private String paymentMethod;

        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }

        public User getCustomer() { return customer; }
        public void setCustomer(User customer) { this.customer = customer; }

        public List<String> getItems() { return items; }
        public void setItems(List<String> items) { this.items = items; }

        public List<Integer> getQuantities() { return quantities; }
        public void setQuantities(List<Integer> quantities) { this.quantities = quantities; }

        public double getTotal() { return total; }
        public void setTotal(double total) { this.total = total; }

        public String getOrderDate() { return orderDate; }
        public void setOrderDate(String orderDate) { this.orderDate = orderDate; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getPaymentStatus() { return paymentStatus; }
        public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    }

    // ==================================================================
    // Servlet doGet
    // ==================================================================

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();

        if (pathInfo == null || pathInfo.equals("/")) {
            // GET /demo/orders - Get all orders for current user/session
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();
            out.print("{\"orders\": [");
            var orderList = getAllOrders();
            for (int i = 0; i < orderList.size(); i++) {
                DemoOrder order = orderList.get(i);
                out.print("{\"orderId\": \"" + order.getOrderId() + "\""
                        + ", \"customer\": \"" + (order.getCustomer() != null ? order.getCustomer().getName() : "Unknown") + "\""
                        + ", \"status\": \"" + order.getStatus() + "\""
                        + ", \"total\": " + order.getTotal()
                        + ", \"paymentStatus\": \"" + order.getPaymentStatus() + "\""
                        + "}");
                if (i < orderList.size() - 1) {
                    out.print(",");
                }
            }
            out.print("]}");
            out.flush();

        } else if (pathInfo.equals("/cart")) {
            // GET /demo/cart - Get current cart from session
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();
            @SuppressWarnings("unchecked")
            Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
            if (cart != null && !cart.isEmpty()) {
                out.print("{\"items\": {");
                boolean first = true;
                for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                    if (!first) out.print(",");
                    out.print("\"" + entry.getKey() + "\": " + entry.getValue());
                    first = false;
                }
                out.print("}, \"totalItems\": " + cart.size());
            } else {
                out.print("{\"items\": {}, \"totalItems\": 0}");
            }
            out.flush();

        } else if (pathInfo.startsWith("/")) {
            // GET /demo/orders/{id} - Get specific order
            String orderId = pathInfo.substring(1);
            DemoOrder order = getOrder(orderId);
            if (order != null) {
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                PrintWriter out = response.getWriter();
                out.print("{\"orderId\": \"" + order.getOrderId() + "\""
                        + ", \"customer\": \"" + (order.getCustomer() != null ? order.getCustomer().getName() : "Unknown") + "\""
                        + ", \"status\": \"" + order.getStatus() + "\""
                        + ", \"total\": " + order.getTotal()
                        + ", \"paymentStatus\": \"" + order.getPaymentStatus() + "\""
                        + ", \"paymentMethod\": \"" + order.getPaymentMethod() + "\""
                        + "}");
                out.flush();
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("{\"error\": \"Order not found\"}");
            }
        }
    }

    // ==================================================================
    // Servlet doPost
    // ==================================================================

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();

        if (pathInfo != null && pathInfo.equals("/cart/add")) {
            // POST /demo/cart/add - Add item to cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = request.getParameter("foodItemId");
                String quantityParam = request.getParameter("quantity");

                if (itemId == null || itemId.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Missing food item ID\"}");
                    out.flush();
                    return;
                }

                int quantity = 1;
                if (quantityParam != null && !quantityParam.trim().isEmpty()) {
                    try {
                        quantity = Integer.parseInt(quantityParam.trim());
                        if (quantity < 1) quantity = 1;
                    } catch (NumberFormatException e) {
                        quantity = 1;
                    }
                }

                addToCart(itemId, quantity);
                int cartCount = getCart().size();

                out.print("{\"success\": true, \"message\": \"Item added to cart\", \"cartCount\": " + cartCount + "}");
                out.flush();

            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (pathInfo != null && pathInfo.equals("/cart/update")) {
            // POST /demo/cart/update - Update cart item quantity
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = request.getParameter("foodItemId");
                String quantityParam = request.getParameter("quantity");

                if (itemId == null || itemId.trim().isEmpty() || quantityParam == null || quantityParam.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Missing parameters\"}");
                    out.flush();
                    return;
                }

                int quantity = Integer.parseInt(quantityParam.trim());
                updateCartItem(itemId, quantity);

                out.print("{\"success\": true, \"message\": \"Cart updated\"}");
                out.flush();

            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (pathInfo != null && pathInfo.equals("/cart/remove")) {
            // POST /demo/cart/remove - Remove item from cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = request.getParameter("foodItemId");

                if (itemId == null || itemId.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Missing food item ID\"}");
                    out.flush();
                    return;
                }

                removeFromCart(itemId);

                out.print("{\"success\": true, \"message\": \"Item removed from cart\"}");
                out.flush();

            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (pathInfo != null && pathInfo.equals("/cart/clear")) {
            // POST /demo/cart/clear - Clear entire cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                clearCart();
                out.print("{\"success\": true, \"message\": \"Cart cleared\"}");
                out.flush();

            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (pathInfo != null && pathInfo.equals("/orders/checkout")) {
            // POST /demo/orders/checkout - Create order from cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                // Get parameters
                String customerName = request.getParameter("customerName");
                String customerPhone = request.getParameter("customerPhone");
                String deliveryAddress = request.getParameter("deliveryAddress");
                String deliveryCity = request.getParameter("deliveryCity");
                String deliveryPincode = request.getParameter("deliveryPincode");
                String specialInstructions = request.getParameter("specialInstructions");
                String paymentMethod = request.getParameter("paymentMethod");

                // Get current user from session
                User customer = null;
                if (session != null) {
                    customer = (User) session.getAttribute("loggedInUser");
                }
                if (customer == null) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"User not authenticated\"}");
                    out.flush();
                    return;
                }

                // Get current cart
                Map<String, Integer> cart = getCart();
                if (cart == null || cart.isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Cart is empty\"}");
                    out.flush();
                    return;
                }

                // Create order
                String orderId = createOrder(customer, paymentMethod);

                // Clear cart
                clearCart();

                // Return success
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String orderDate = sdf.format(new Date());

                out.print("{\"success\": true, \"orderId\": \"" + orderId + "\""
                        + ", \"customer\": \"" + customer.getName() + "\""
                        + ", \"total\": " + getTotalForOrder(orderId)
                        + ", \"status\": \"PENDING\""
                        + ", \"orderDate\": \"" + orderDate + "\""
                        + "}");
                out.flush();

            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error: " + e.getMessage() + "\"}");
                out.flush();
            }

        } else {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.getWriter().write("{\"error\": \"Endpoint not found\"}");
        }
    }

    // ==================================================================
    // Order creation method
    // ==================================================================

    private String createOrder(User customer, String paymentMethod) {
        Map<String, Integer> cart = getCart();
        if (cart == null || cart.isEmpty()) {
            throw new IllegalStateException("Cart is empty, cannot create order");
        }

        String orderId = "ORD-" + String.format("%06d", nextOrderId++);
        // Compute total using DemoDataService via classpath resource loading
        double total = 0;
        try {
            java.util.List<String[]> allItems = com.restaurant.service.DemoDataService.loadMenuItems();
            java.util.Map<String, Integer> priceMap = new java.util.HashMap<>();
            for (String[] item : allItems) {
                if (item.length >= 5 && item[4] != null) {
                    priceMap.put(item[0], Integer.parseInt(item[4]));
                }
            }
            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                Integer price = priceMap.get(entry.getKey());
                if (price != null) {
                    total += price * entry.getValue();
                }
            }
        } catch (Exception e) {
            // Fallback: use item IDs as price if lookup fails
            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                total += Math.abs(entry.getKey().hashCode() % 100 + 50) * entry.getValue();
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String orderDate = sdf.format(new Date());

        DemoOrder order = new DemoOrder();
        order.setOrderId(orderId);
        order.setCustomer(customer);
        order.setItems(new ArrayList<>(cart.keySet()));
        order.setQuantities(new ArrayList<>(cart.values()));
        order.setTotal(total);
        order.setOrderDate(orderDate);
        order.setStatus("PENDING");
        order.setPaymentStatus("DEMO");
        order.setPaymentMethod(paymentMethod != null ? paymentMethod : "NOT_REQUIRED");

        orders.put(orderId, order);
        // Persist to session for survival across redirects
        if (session != null) {
            session.setAttribute("demoOrders", orders);
        }

        return orderId;
    }
}