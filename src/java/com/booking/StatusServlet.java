package com.booking;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet("/check-status")
public class StatusServlet extends HttpServlet {
    // Import Map
    private static final ConcurrentHashMap<String, OrderInfo> PENDING_ORDERS = BookingServlet.PENDING_ORDERS;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String orderId = request.getParameter("orderId");
        try {
            // Ưu tiên check DB (paid)
            String dbStatus = DBUtil.getOrderStatus(orderId);
            if (!"not_found".equals(dbStatus)) {
                response.getWriter().write(dbStatus);
                return;
            }
            // Fallback check Map (pending)
            if (PENDING_ORDERS.containsKey(orderId)) {
                response.getWriter().write("pending");
                return;
            }
            response.getWriter().write("not_found");
        } catch (SQLException e) {
            response.getWriter().write("error");
        }
    }
}