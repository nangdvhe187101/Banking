package com.booking;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/booking")
public class BookingServlet extends HttpServlet {
    // Static Map để cache pending orders (thread-safe)
    public static final ConcurrentHashMap<String, OrderInfo> PENDING_ORDERS = new ConcurrentHashMap<>();

    private static final String BANK_ACCOUNT = "00000807297"; // Số TK/VA từ SEPay
    private static final String BANK_NAME = "TPBank";

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String customerName = request.getParameter("name");
        String bookingDate = request.getParameter("date");
        double amount = Double.parseDouble(request.getParameter("amount"));
        String orderId = UUID.randomUUID().toString();

        // Lưu tạm vào Map thay vì DB
        PENDING_ORDERS.put(orderId, new OrderInfo(customerName, bookingDate, amount));
        System.out.println("PENDING: Cached orderId '" + orderId + "' with amount " + amount);

        // QR URL từ SEPay (cập nhật des để match regex trước: "Booking " + orderId, bỏ #)
        String encodedDes = URLEncoder.encode("Booking " + orderId, "UTF-8");
        String qrUrl = "https://qr.sepay.vn/img?acc=" + BANK_ACCOUNT + "&bank=" + BANK_NAME + "&amount=" + (int)amount + "&des=" + encodedDes;

        request.setAttribute("orderId", orderId);
        request.setAttribute("customerName", customerName);
        request.setAttribute("bookingDate", bookingDate);
        request.setAttribute("amount", amount);
        request.setAttribute("bankAccount", BANK_ACCOUNT);
        request.setAttribute("bankName", BANK_NAME);
        request.setAttribute("qrUrl", qrUrl);
        request.getRequestDispatcher("/confirmation.jsp").forward(request, response);
    }
}