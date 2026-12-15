package com.restaurant.controller;

import com.restaurant.service.DemoDataService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Demo menu endpoint.
 * GET /demo/menu - returns all menu items
 * GET /demo/menu?category=burgers - returns items by category
 * GET /demo/menu/{id} - returns a specific item
 */
public class DemoMenuServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");

        String category = request.getParameter("category");
        String itemId = request.getParameter("id");

        if (itemId != null) {
            // Get specific item
            String[] item = DemoDataService.findMenuItem(itemId);
            if (item != null) {
                StringBuilder sb = new StringBuilder();
                sb.append(String.format(
                    "{\"id\":\"%s\",\"categoryId\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",",
                    item[0], item[1], item[2], item[3]
                ));
                sb.append("\"price\":").append(item[4]).append(",");
                sb.append("\"image\":\"").append(item[5]).append("\",");
                sb.append("\"available\":\"").append(item[6]).append("\",");
                sb.append("\"featured\":\"").append(item[7]).append("\"}");
                response.getWriter().write(sb.toString());
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("{\"error\":\"Menu item not found\"}");
            }
        } else if (category != null) {
            // Get items by category
            List<String[]> items = DemoDataService.findMenuItemsByCategory(category);
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < items.size(); i++) {
                String[] item = items.get(i);
                if (i > 0) sb.append(",");
                sb.append(String.format(
                    "{\"id\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"price\":%s,\"image\":\"%s\",\"available\":%s,\"featured\":%s}",
                    item[0], item[2], item[3], item[4], item[5], item[6], item[7]
                ));
            }
            sb.append("]");
            response.getWriter().write(sb.toString());
        } else {
            // Get all items
            List<String[]> allItems = DemoDataService.getAvailableItems();
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < allItems.size(); i++) {
                String[] item = allItems.get(i);
                if (i > 0) sb.append(",");
                sb.append(String.format(
                    "{\"id\":\"%s\",\"name\":\"%s\",\"description\":\"%s\",\"price\":%s,\"image\":\"%s\",\"available\":%s,\"featured\":%s}",
                    item[0], item[2], item[3], item[4], item[5], item[6], item[7]
                ));
            }
            sb.append("]");
            response.getWriter().write(sb.toString());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}