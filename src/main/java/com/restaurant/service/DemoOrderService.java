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

    private final ServletContext servletContext;

    // In-memory order storage keyed by order ID
    private final Map<String, DemoOrder> orders = new HashMap<>();
    private int nextOrderId = 1;

    public DemoOrderService() {
        // No-arg constructor for servlet instantiation
        this.servletContext = null;
    }

    public DemoOrderService(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    private HttpSession getSession(HttpServletRequest request) {
        return request.getSession(true);
    }

    // ==================================================================
    // Helper methods - defined before servlet methods
    // ==================================================================

    @SuppressWarnings("unchecked")
    public Map<String, DemoOrder> getOrders(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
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
    public Map<String, Integer> getCart(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            @SuppressWarnings("unchecked")
            Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
            if (cart != null) return cart;
        }
        return new HashMap<>();
    }

    public void setCart(HttpServletRequest request, Map<String, Integer> cart) {
        HttpSession session = request.getSession(true);
        session.setAttribute("cart", cart);
    }

    @SuppressWarnings("unchecked")
    public List<DemoOrder> getAllOrders(HttpServletRequest request) {
        List<DemoOrder> result = new ArrayList<>(orders.values());
        HttpSession session = request.getSession(false);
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
    public DemoOrder getOrder(HttpServletRequest request, String orderId) {
        DemoOrder order = orders.get(orderId);
        if (order != null) return order;

        HttpSession session = request.getSession(false);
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

    private double getTotalForOrder(HttpServletRequest request, String orderId) {
        DemoOrder order = getOrder(request, orderId);
        if (order != null) {
            return order.getTotal();
        }
        return 0;
    }

    // ==================================================================
    // Cart operations
    // ==================================================================

    @SuppressWarnings("unchecked")
    public void addToCart(HttpServletRequest request, String itemId, int quantity) {
        Map<String, Integer> cart = getCart(request);
        if (cart == null) cart = new HashMap<>();
        cart.merge(itemId, quantity, Integer::sum);
        setCart(request, cart);
    }

    @SuppressWarnings("unchecked")
    public void updateCartItem(HttpServletRequest request, String itemId, int quantity) {
        Map<String, Integer> cart = getCart(request);
        if (cart == null) {
            if (quantity <= 0) return;
            cart = new HashMap<>();
        }
        if (quantity <= 0) {
            cart.remove(itemId);
        } else {
            cart.put(itemId, quantity);
        }
        setCart(request, cart);
    }

    @SuppressWarnings("unchecked")
    public void removeFromCart(HttpServletRequest request, String itemId) {
        Map<String, Integer> cart = getCart(request);
        if (cart != null) {
            cart.remove(itemId);
            setCart(request, cart);
        }
    }

    public void clearCart(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        session.removeAttribute("cart");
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
        // Distinguish: GET /demo/orders (orders), GET /demo/cart (cart)
        boolean isCartGet = request.getRequestURI().endsWith("/demo/cart");

        if (isCartGet) {
            // GET /demo/cart - Get current cart from session
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();
            @SuppressWarnings("unchecked")
            Map<String, Integer> cart = getCart(request);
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

        } else if (pathInfo == null || pathInfo.equals("/") || pathInfo.isEmpty()) {
            // GET /demo/orders - Get all orders for current user/session
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();
            out.print("{\"orders\": [");
            var orderList = getAllOrders(request);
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

        } else if (pathInfo.startsWith("/")) {
            // GET /demo/orders/{id} - Get specific order
            String orderId = pathInfo.substring(1);
            DemoOrder order = getOrder(request, orderId);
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

    /**
     * Read the request body and extract a JSON string field value
     * (e.g. "foodItemId" from {"foodItemId":"1","quantity":1}).
     * Falls back to request parameters if body is not JSON.
     * Caches the parsed body so multiple field reads work.
     */
    private String readJsonField(HttpServletRequest request, String field) throws IOException {
        String cached = (String) request.getAttribute("demoJsonBody");
        if (cached == null) {
            String contentType = request.getContentType();
            if (contentType != null && contentType.contains("application/json")) {
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = request.getReader()) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }
                cached = body.toString();
                request.setAttribute("demoJsonBody", cached);
            }
        }
        if (cached != null) {
            return extractJsonFieldFromString(cached, field);
        }
        return request.getParameter(field);
    }

    /**
     * Extract a string/number field value from a JSON string
     */
    private String extractJsonFieldFromString(String json, String field) {
        String pattern = "\"" + field + "\"";
        int idx = json.indexOf(pattern);
        if (idx < 0) return null;
        int colonIdx = json.indexOf(":", idx + pattern.length());
        if (colonIdx < 0) return null;
        int start = colonIdx + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length()) return null;
        if (json.charAt(start) == '"') {
            start++;
            int end = json.indexOf("\"", start);
            if (end < 0) return null;
            return json.substring(start, end);
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}'
                    && !Character.isWhitespace(json.charAt(end))) end++;
            return json.substring(start, end);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();
        // With /demo/cart/* mapping, getPathInfo() returns just /add (without /demo/cart prefix)
        String op = pathInfo != null ? pathInfo.substring(1) : null; // strip leading /

        if (op != null && op.equals("add")) {
            // POST /demo/cart/add - Add item to cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = readJsonField(request, "id");
                if (itemId == null || itemId.trim().isEmpty()) {
                    itemId = readJsonField(request, "foodItemId");
                }
                String quantityParam = readJsonField(request, "quantity");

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

                addToCart(request, itemId, quantity);
                int cartCount = getCart(request).size();

                out.print("{\"success\": true, \"message\": \"Item added to cart\", \"cartCount\": " + cartCount + "}");
                out.flush();

            } catch (Exception e) {
                log("DemoOrderService: add to cart failed", e);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (op != null && op.equals("update")) {
            // POST /demo/cart/update - Update cart item quantity
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = readJsonField(request, "id"); if (itemId == null || itemId.trim().isEmpty()) { itemId = readJsonField(request, "foodItemId"); }
                String quantityParam = readJsonField(request, "quantity");

                if (itemId == null || itemId.trim().isEmpty() || quantityParam == null || quantityParam.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Missing parameters\"}");
                    out.flush();
                    return;
                }

                int quantity = Integer.parseInt(quantityParam.trim());
                updateCartItem(request, itemId, quantity);

                out.print("{\"success\": true, \"message\": \"Cart updated\"}");
                out.flush();

            } catch (Exception e) {
                log("DemoOrderService: cart update failed", e);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (op != null && op.equals("remove")) {
            // POST /demo/cart/remove - Remove item from cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String itemId = readJsonField(request, "id"); if (itemId == null || itemId.trim().isEmpty()) { itemId = readJsonField(request, "foodItemId"); }

                if (itemId == null || itemId.trim().isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Missing food item ID\"}");
                    out.flush();
                    return;
                }

                removeFromCart(request, itemId);

                out.print("{\"success\": true, \"message\": \"Item removed from cart\"}");
                out.flush();

            } catch (Exception e) {
                log("DemoOrderService: cart remove failed", e);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (op != null && op.equals("clear")) {
            // POST /demo/cart/clear - Clear entire cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                clearCart(request);
                out.print("{\"success\": true, \"message\": \"Cart cleared\"}");
                out.flush();

            } catch (Exception e) {
                log("DemoOrderService: cart clear failed", e);
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"success\": false, \"message\": \"Server error\"}");
                out.flush();
            }

        } else if (op != null && op.equals("orders/checkout")) {
            // POST /demo/orders/checkout - Create order from cart
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            PrintWriter out = response.getWriter();

            try {
                String paymentMethod = readJsonField(request, "paymentMethod");

                // Get current user from session
                HttpSession session = request.getSession(false);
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
                Map<String, Integer> cart = getCart(request);
                if (cart == null || cart.isEmpty()) {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"success\": false, \"message\": \"Cart is empty\"}");
                    out.flush();
                    return;
                }

                // Create order
                String orderId = createOrder(request, customer, paymentMethod);

                // Clear cart
                clearCart(request);

                // Return success
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String orderDate = sdf.format(new Date());

                out.print("{\"success\": true, \"orderId\": \"" + orderId + "\""
                        + ", \"customer\": \"" + customer.getName() + "\""
                        + ", \"total\": " + getTotalForOrder(request, orderId)
                        + ", \"status\": \"PENDING\""
                        + ", \"orderDate\": \"" + orderDate + "\""
                        + "}");
                out.flush();

            } catch (Exception e) {
                log("DemoOrderService: checkout failed", e);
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

    private String createOrder(HttpServletRequest request, User customer, String paymentMethod) {
        Map<String, Integer> cart = getCart(request);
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
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute("demoOrders", orders);
        }

        return orderId;
    }
}