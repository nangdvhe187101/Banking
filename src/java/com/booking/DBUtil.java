package com.booking;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Date; // Thêm import cho DATE
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat; // Để parse String → Date

public class DBUtil {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/booking_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "123456"; // Thay bằng pass thực

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Driver not found", e);
        }
    }

    // saveOrder: Parse bookingDate String → java.sql.Date
    public static void saveOrder(String orderId, String customerName, String bookingDateStr, double amount, String status, String transactionId) throws SQLException {
        // Parse String → Date (giả sử format "yyyy-MM-dd" từ form)
        java.sql.Date bookingDate = null;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            java.util.Date utilDate = sdf.parse(bookingDateStr);
            bookingDate = new Date(utilDate.getTime());
        } catch (Exception e) {
            throw new SQLException("Invalid booking date format: " + bookingDateStr, e);
        }

        String sql = "INSERT INTO orders (id, customer_name, booking_date, amount, status, transaction_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, orderId);
            pstmt.setString(2, customerName);
            pstmt.setDate(3, bookingDate); // Set DATE
            pstmt.setDouble(4, amount);
            pstmt.setString(5, status); // 'paid'
            pstmt.setString(6, transactionId);
            pstmt.executeUpdate();
        }
    }

    public static String getOrderStatus(String orderId) throws SQLException {
        String sql = "SELECT status FROM orders WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, orderId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("status");
            }
            return "not_found";
        }
    }
}