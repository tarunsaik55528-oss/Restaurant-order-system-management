package com.restaurant.service;

import com.restaurant.model.User;
import jakarta.servlet.ServletContext;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Demo data service for loading menu and category data from JSON files.
 * Completely file-based — no database connection required.
 * Loads resources via ServletContext for WAR-safe classpath access.
 */
public class DemoDataService {

    private final ServletContext servletContext;

    public DemoDataService(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    /**
     * Load demousers.json from classpath (packaged in WAR at WEB-INF/classes/demousers.json)
     */
    public static List<User> loadDemoUsers() {
        InputStream is = DemoDataService.class.getClassLoader()
                .getResourceAsStream("demo/demousers.json");
        if (is == null) {
            // Fallback: try from current thread context classloader
            is = Thread.currentThread().getContextClassLoader()
                    .getResourceAsStream("demo/demousers.json");
        }
        if (is == null) {
            throw new RuntimeException("Cannot find demo/demousers.json on classpath");
        }
        try {
            return parseDemoUsers(readAllText(is));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load demo users", e);
        } finally {
            try { is.close(); } catch (IOException ignored) {}
        }
    }

    private static String readAllText(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static List<User> parseDemoUsers(String json) {
        List<User> users = new ArrayList<>();
        // Simple JSON parser for the demousers.json format
        // {"users": [{"name":"Nitesh","email":"nitesh@demo.local","password":"Nitesh@123","role":"CUSTOMER"}, ...]}
        int usersIdx = json.indexOf("\"users\"");
        if (usersIdx < 0) return users;

        int bracketIdx = json.indexOf('[', usersIdx);
        int endIdx = json.lastIndexOf(']');
        if (bracketIdx < 0 || endIdx < 0) return users;

        String usersJson = json.substring(bracketIdx, endIdx + 1);
        // Parse each user object
        int start = 0;
        while (start < usersJson.length()) {
            int userStart = usersJson.indexOf('{', start);
            if (userStart < 0) break;
            int userEnd = usersJson.indexOf('}', userStart);
            if (userEnd < 0) break;
            String userJson = usersJson.substring(userStart, userEnd + 1);

            String name = extractJsonField(userJson, "name");
            String email = extractJsonField(userJson, "email");
            String password = extractJsonField(userJson, "password");
            String role = extractJsonField(userJson, "role");

            if (name != null && email != null && password != null && role != null) {
                User user = new User();
                user.setName(name);
                user.setEmail(email);
                user.setPasswordHash(password);
                user.setRole(role);
                users.add(user);
            }
            start = userEnd + 1;
        }
        return users;
    }

    private static String extractJsonField(String json, String field) {
        // First try: quoted string value ("field":"value")
        String quotedPattern = "\"" + field + "\":\"";
        int idx = json.indexOf(quotedPattern);
        if (idx >= 0) {
            int start = idx + quotedPattern.length();
            int end = json.indexOf('"', start);
            if (end > start) {
                return json.substring(start, end);
            }
        }

        // Second try: unquoted boolean or value ("field": true/"field": false/"field": 123)
        String unquotedPattern = "\"" + field + "\": ";
        idx = json.indexOf(unquotedPattern);
        if (idx >= 0) {
            int start = idx + unquotedPattern.length();
            // Get the value until comma, space, or closing brace
            int end = json.indexOf(",", start);
            if (end < 0) end = json.indexOf("}", start);
            if (end < 0) return null;
            String value = json.substring(start, end).trim();
            // Return boolean values as strings, numeric values as-is
            if (value.equalsIgnoreCase("true")) return "true";
            if (value.equalsIgnoreCase("false")) return "false";
            // Could be a number - return as-is
            return value;
        }

        return null;
    }

    /**
     * Load categories.json from classpath
     */
    @SuppressWarnings("unchecked")
    public static List<String[]> loadCategories() {
        InputStream is = DemoDataService.class.getClassLoader()
                .getResourceAsStream("demo/categories.json");
        if (is == null) {
            throw new RuntimeException("Cannot find demo/categories.json on classpath");
        }
        try {
            String json = readAllText(is);
            return parseCategories(json);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load categories", e);
        } finally {
            try { is.close(); } catch (IOException ignored) {}
        }
    }

    @SuppressWarnings("unchecked")
    private static List<String[]> parseCategories(String json) {
        List<String[]> categories = new ArrayList<>();
        // Parse JSON array of {id, name, description}
        int start = 0;
        while (start < json.length()) {
            int objStart = json.indexOf('{', start);
            if (objStart < 0) break;
            int objEnd = json.indexOf('}', objStart);
            if (objEnd < 0) break;
            String objJson = json.substring(objStart, objEnd + 1);

            String id = extractJsonField(objJson, "id");
            String name = extractJsonField(objJson, "name");
            String description = extractJsonField(objJson, "description");

            if (id != null && name != null) {
                categories.add(new String[]{id, name, description});
            }
            start = objEnd + 1;
        }
        return categories;
    }

    /**
     * Load menu-items.json from classpath
     */
    @SuppressWarnings("unchecked")
    public static List<String[]> loadMenuItems() {
        InputStream is = DemoDataService.class.getClassLoader()
                .getResourceAsStream("demo/menu-items.json");
        if (is == null) {
            throw new RuntimeException("Cannot find demo/menu-items.json on classpath");
        }
        try {
            String json = readAllText(is);
            return parseMenuItems(json);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load menu items", e);
        } finally {
            try { is.close(); } catch (IOException ignored) {}
        }
    }

    @SuppressWarnings("unchecked")
    private static List<String[]> parseMenuItems(String json) {
        List<String[]> items = new ArrayList<>();
        // Parse JSON object with "menuItems" array
        int miIdx = json.indexOf("\"menuItems\"");
        if (miIdx < 0) return items;

        int bracketIdx = json.indexOf('[', miIdx);
        int endIdx = json.lastIndexOf(']');
        if (bracketIdx < 0 || endIdx < 0) return items;

        String itemsJson = json.substring(bracketIdx, endIdx + 1);
        int start = 0;
        while (start < itemsJson.length()) {
            int objStart = itemsJson.indexOf('{', start);
            if (objStart < 0) break;
            int objEnd = itemsJson.lastIndexOf('}', objStart);
            if (objEnd < 0) break;
            // Find matching closing brace (handle nested)
            int depth = 0;
            int pos = objStart;
            while (pos < itemsJson.length()) {
                char c = itemsJson.charAt(pos);
                if (c == '{') depth++;
                if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        objEnd = pos;
                        break;
                    }
                }
                pos++;
            }
            if (objEnd < objStart) { start = objStart + 1; continue; }

            String objJson = itemsJson.substring(objStart, objEnd + 1);

            String id = extractJsonField(objJson, "id");
            String categoryId = extractJsonField(objJson, "categoryId");
            String name = extractJsonField(objJson, "name");
            String description = extractJsonField(objJson, "description");
            String price = extractJsonField(objJson, "price");
            String image = extractJsonField(objJson, "image");
            String available = extractJsonField(objJson, "available");
            String featured = extractJsonField(objJson, "featured");

            if (id != null && categoryId != null && name != null && price != null) {
                items.add(new String[]{
                        id, categoryId, name, description, price, image, available, featured
                });
            }
            start = objEnd + 1;
        }
        return items;
    }

    /**
     * Find a category by its ID
     */
    @SuppressWarnings("unchecked")
    public static String[] findCategory(String categoryId) {
        List<String[]> categories = loadCategories();
        for (String[] cat : categories) {
            if (cat[0].equals(categoryId)) {
                return cat;
            }
        }
        return null;
    }

    /**
     * Find menu items by category ID
     */
    @SuppressWarnings("unchecked")
    public static List<String[]> findMenuItemsByCategory(String categoryId) {
        List<String[]> allItems = loadMenuItems();
        List<String[]> result = new ArrayList<>();
        for (String[] item : allItems) {
            if (categoryId.equals(item[1])) {
                result.add(item);
            }
        }
        return result;
    }

    /**
     * Find a specific menu item by ID
     */
    @SuppressWarnings("unchecked")
    public static String[] findMenuItem(String itemId) {
        List<String[]> allItems = loadMenuItems();
        for (String[] item : allItems) {
            if (item[0].equals(itemId)) {
                return item;
            }
        }
        return null;
    }

    /**
     * Get all featured menu items
     */
    @SuppressWarnings("unchecked")
    public static List<String[]> getFeaturedItems() {
        List<String[]> allItems = loadMenuItems();
        List<String[]> featured = new ArrayList<>();
        for (String[] item : allItems) {
            if ("true".equals(item[7])) {
                featured.add(item);
            }
        }
        return featured;
    }

    /**
     * Get all available menu items
     */
    @SuppressWarnings("unchecked")
    public static List<String[]> getAvailableItems() {
        List<String[]> allItems = loadMenuItems();
        List<String[]> available = new ArrayList<>();
        for (String[] item : allItems) {
            if ("true".equals(item[6])) {
                available.add(item);
            }
        }
        return available;
    }
}