package com.restaurant.service;

import com.restaurant.model.User;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Demo order service for managing orders in HttpSession memory.
 * Completely file-based — no database connection required.
 * Orders persist for the running application session;
 * may reset on container restart (acceptable for demo mode).
 */
public class DemoOrderService {

    private final HttpSession session;
    private final ServletContext servletContext;

    // In-memory order storage keyed by order ID
    private final Map<String, DemoOrder> orders = new HashMap<>();
    private int nextOrderId = 1;

    public DemoOrderService(HttpSession session, ServletContext servletContext) {
        this.session = session;
        this.servletContext = servletContext;
        // Initialize from existing session orders if any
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

    /**
     * Get the current user's cart from session
     */
    @SuppressWarnings("unchecked")
    public Map<String, Integer> getCart() {
        return (Map<String, Integer>) session.getAttribute("cart");
    }

    /**
     * Set the cart in session
     */
    public void setCart(Map<String, Integer> cart) {
        session.setAttribute("cart", cart);
    }

    /**
     * Add item to cart. itemId is the menu item id, quantity defaults to 1.
     */
    public void addToCart(String itemId, int quantity) {
        Map<String, Integer> cart = getCart();
        if (cart == null) cart = new HashMap<>();
        cart.merge(itemId, quantity, Integer::sum);
        setCart(cart);
    }

    /**
     * Update cart item quantity
     */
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

    /**
     * Remove item from cart
     */
    public void removeFromCart(String itemId) {
        Map<String, Integer> cart = getCart();
        if (cart != null) {
            cart.remove(itemId);
            setCart(cart);
        }
    }

    /**
     * Clear the cart
     */
    public void clearCart() {
        session.removeAttribute("cart");
    }

    /**
     * Create a new order from the current cart
     */
    public DemoOrder createOrder(User customer, String paymentMethod) {
        Map<String, Integer> cart = getCart();
        if (cart == null || cart.isEmpty()) {
            throw new IllegalStateException("Cart is empty, cannot create order");
        }

        String orderId = "ORD-" + String.format("%06d", nextOrderId++);
        double total = cart.entrySet().stream()
                .mapToDouble(entry -> {
                    String[] item = DemoDataService.findMenuItem(entry.getKey());
                    if (item != null) {
                        try {
                            return Double.parseDouble(item[4]) * entry.getValue();
                        } catch (NumberFormatException e) {
                            return 0;
                        }
                    }
                    return 0;
                })
                .sum();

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
        session.setAttribute("demoOrders", orders);

        return order;
    }

    /**
     * Get an order by ID
     */
    @SuppressWarnings("unchecked")
    public DemoOrder getOrder(String orderId) {
        DemoOrder order = orders.get(orderId);
        if (order != null) return order;

        // Try session storage
        @SuppressWarnings("unchecked")
        Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
        if (storedOrders != null) {
            order = storedOrders.get(orderId);
            if (order != null) return order;
        }
        return null;
    }

    /**
     * Get all orders for the current user/session
     */
    @SuppressWarnings("unchecked")
    public List<DemoOrder> getAllOrders() {
        List<DemoOrder> result = new ArrayList<>(orders.values());
        @SuppressWarnings("unchecked")
        Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
        if (storedOrders != null) {
            result.addAll(storedOrders.values());
        }
        return result;
    }

    /**
     * Update order status
     */
    public void updateOrderStatus(String orderId, String status) {
        DemoOrder order = getOrder(orderId);
        if (order != null) {
            order.setStatus(status);
            // Persist
            @SuppressWarnings("unchecked")
            Map<String, DemoOrder> storedOrders = (Map<String, DemoOrder>) session.getAttribute("demoOrders");
            if (storedOrders != null) {
                storedOrders.put(orderId, order);
                session.setAttribute("demoOrders", storedOrders);
            }
        }
    }

    /**
     * Get orders filtered by status
     */
    @SuppressWarnings("unchecked")
    public List<DemoOrder> getOrdersByStatus(String status) {
        return getAllOrders().stream()
                .filter(o -> status.equals(o.getStatus()))
                .collect(Collectors.toList());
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
}