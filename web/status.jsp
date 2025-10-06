<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Kiểm Tra Trạng Thái</title>
    <style>
        body { font-family: Arial, sans-serif; max-width: 600px; margin: 50px auto; padding: 20px; }
        input, button { padding: 10px; margin: 5px; }
        #status { margin-top: 20px; padding: 10px; border: 1px solid #ddd; }
        .paid { color: green; }
        .pending { color: orange; }
        .error { color: red; }
    </style>
</head>
<body>
    <h1>Kiểm Tra Trạng Thái Booking</h1>
    <input type="text" id="orderId" placeholder="Nhập ID Booking" value="<%= request.getParameter("orderId") != null ? request.getParameter("orderId") : "" %>">
    <button onclick="checkStatus()">Kiểm Tra</button>
    
    <div id="status"></div>

    <script>
        function checkStatus() {
            const orderId = document.getElementById('orderId').value.trim();
            if (!orderId) {
                alert('Vui lòng nhập ID Booking!');
                return;
            }
            fetch('/bookingapp/check-status?orderId=' + encodeURIComponent(orderId))
                .then(response => response.text())
                .then(data => {
                    const statusDiv = document.getElementById('status');
                    let className = 'error';
                    let message = 'Lỗi kết nối';
                    if (data === 'paid') {
                        className = 'paid';
                        message = 'Đã thanh toán thành công!';
                    } else if (data === 'pending') {
                        className = 'pending';
                        message = 'Đang chờ thanh toán...';
                    } else if (data === 'not_found') {
                        message = 'Không tìm thấy booking.';
                    }
                    statusDiv.innerHTML = '<p class="' + className + '">Trạng thái: ' + message + '</p>';
                })
                .catch(err => {
                    document.getElementById('status').innerHTML = '<p class="error">Lỗi: ' + err + '</p>';
                });
        }
        // Auto check nếu có orderId từ URL
        const urlParams = new URLSearchParams(window.location.search);
        if (urlParams.get('orderId')) {
            document.getElementById('orderId').value = urlParams.get('orderId');
            checkStatus();
        }
    </script>
</body>
</html>