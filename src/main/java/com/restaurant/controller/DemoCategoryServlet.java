package com.restaurant.controller;

import com.restaurant.service.DemoDataService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Demo category endpoint.
 * GET /demo/categories - returns all categories
 */
public class DemoCategoryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        List<String[]> categories = DemoDataService.loadCategories();
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < categories.size(); i++) {
            String[] cat = categories.get(i);
            if (i > 0) sb.append(",");
            sb.append(String.format(
                "{\"id\":\"%s\",\"name\":\"%s\",\"description\":\"%s\"}",
                cat[0], cat[1], cat[2]
            ));
        }
        sb.append("]");
        response.getWriter().write(sb.toString());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}