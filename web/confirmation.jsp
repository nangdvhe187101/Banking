<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Xác Nhận Booking</title>
    <style>
        body { font-family: Arial, sans-serif; max-width: 600px; margin: 50px auto; padding: 20px; text-align: center; }
        img { max-width: 200px; margin: 20px 0; border: 1px solid #ddd; }
        .info { background: #f8f9fa; padding: 15px; border-radius: 5px; margin: 10px 0; }
        .fallback { font-size: 12px; color: #666; margin-top: 10px; }
    </style>
</head>
<body>
    <h1>Booking Thành Công! Vui lòng thanh toán:</h1>
    
    <div class="info">
        <p><strong>ID Booking:</strong> <%= request.getAttribute("orderId") %></p>
        <p><strong>Tên:</strong> <%= request.getAttribute("customerName") %></p>
        <p><strong>Ngày:</strong> <%= request.getAttribute("bookingDate") %></p>
        <p><strong>Số tiền:</strong> <%= request.getAttribute("amount") %> VND</p>
    </div>
    
    <div class="info">
        <p><strong>Số tài khoản:</strong> <%= request.getAttribute("bankAccount") %> (<%= request.getAttribute("bankName") %>)</p>
        <p><strong>Nội dung chuyển khoản:</strong> Booking #<%= request.getAttribute("orderId") %></p>
        <p>Chuyển khoản xong, hệ thống sẽ tự động xác nhận trong 10-30 giây (qua SEPay).</p>
    </div>
    
    <img src="<%= request.getAttribute("qrUrl") %>" alt="QR Code Thanh Toán" onerror="this.style.display='none'; this.nextElementSibling.style.display='block';" />
    <div class="fallback" style="display: none;">QR không tải được? Copy thông tin trên để chuyển thủ công.</div>
    <p><small>Quét QR để chuyển nhanh (tự động điền TK, tiền, nội dung).</small></p>
    
    <a href="status.jsp?orderId=<%= request.getAttribute("orderId") %>">Kiểm tra trạng thái</a>
</body>
</html>