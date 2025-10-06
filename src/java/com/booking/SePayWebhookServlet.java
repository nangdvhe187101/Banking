package com.booking;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@WebServlet("/sepay-webhook")
public class SePayWebhookServlet extends HttpServlet {
    private static final String API_KEY = "MMHYR2DF5N2KOCGU5NJSPDEYKSAU2AOOID40AZLRBCBMVP"; // API Key từ SEPay dashboard

    // Access public Map từ BookingServlet
    private static final ConcurrentHashMap<String, OrderInfo> PENDING_ORDERS = BookingServlet.PENDING_ORDERS;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        System.out.println("=== SEPay Webhook HIT START ===");
        System.out.println("Timestamp: " + new Date());
        System.out.println("IP: " + request.getRemoteAddr());

        // Log all headers
        java.util.Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            System.out.println("Header: " + headerName + " = " + request.getHeader(headerName));
        }

        // Đọc raw payload trước verify
        StringBuilder payloadBuilder = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                payloadBuilder.append(line);
            }
        }
        String payload = payloadBuilder.toString();
        System.out.println("RAW PAYLOAD: " + payload);

        // Verify X-SEPay-Signature (HMAC-SHA256 hex lowercase theo docs SEPay)
        String signatureHeader = request.getHeader("X-SEPay-Signature");
        if (signatureHeader == null) {
            System.out.println("ERROR: Missing X-SEPay-Signature");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Missing Signature\"}");
            System.out.println("=== Webhook END (401) ===");
            return;
        }

        String expectedSignature = null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(API_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            expectedSignature = bytesToHex(hash).toLowerCase();
            System.out.println("Computed signature: " + expectedSignature);
            System.out.println("Received signature: " + signatureHeader);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            System.out.println("ERROR: Signature computation failed - " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"success\": false, \"message\": \"Signature Error\"}");
            System.out.println("=== Webhook END (500) ===");
            return;
        }

        if (!signatureHeader.equals(expectedSignature)) {
            System.out.println("ERROR: Invalid Signature - Mismatch");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid Signature\"}");
            System.out.println("=== Webhook END (401) ===");
            return;
        }
        System.out.println("Signature verified OK");

        // Parse JSON sau khi verify
        JsonObject json = null;
        try {
            JsonParser parser = new JsonParser();
            JsonElement element = parser.parse(new StringReader(payload));
            if (element.isJsonObject()) {
                json = element.getAsJsonObject();
                System.out.println("JSON parsed OK - Keys: " + json.keySet());
            } else {
                throw new JsonSyntaxException("Payload is not a JSON object");
            }
        } catch (JsonSyntaxException e) {
            System.out.println("ERROR: Invalid JSON - " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\": false, \"message\": \"Invalid JSON\"}");
            System.out.println("=== Webhook END (400) ===");
            return;
        }

        // Extract fields (fallback cho transferAmount nếu amount không có)
        String transactionId = json.has("id") ? json.get("id").getAsString() : "N/A";
        double amount = json.has("amount") ? json.get("amount").getAsDouble() : (json.has("transferAmount") ? json.get("transferAmount").getAsDouble() : 0);
        String content = json.has("content") ? json.get("content").getAsString() : "";
        String description = json.has("description") ? json.get("description").getAsString() : content;
        String reference = json.has("orderCode") ? json.get("orderCode").getAsString() : (json.has("referenceCode") ? json.get("referenceCode").getAsString() : "");
        String status = json.has("status") ? json.get("status").getAsString() : (json.has("transferType") ? json.get("transferType").getAsString() : "N/A"); // Fallback cho transferType nếu status không có

        System.out.println("EXTRACTED FIELDS:");
        System.out.println(" - transactionId: " + transactionId);
        System.out.println(" - amount: " + amount);
        System.out.println(" - content/description: '" + content + "'");
        System.out.println(" - reference/orderCode: '" + reference + "'");
        System.out.println(" - status/transferType: " + status);

        // Xử lý nếu thành công (status "success" hoặc transferType "in")
        if ("success".equals(status) || "in".equals(status)) {
            String orderId = extractOrderId(content, description, reference);
            if (orderId != null) {
                OrderInfo info = PENDING_ORDERS.get(orderId);
                if (info != null && Math.abs(info.amount - amount) < 0.01) {
                    try {
                        // Lưu DB với status='paid'
                        DBUtil.saveOrder(orderId, info.customerName, info.bookingDate, amount, "paid", transactionId);
                        PENDING_ORDERS.remove(orderId); // Xóa cache
                        System.out.println("SUCCESS: Saved to DB orderId '" + orderId + "' as 'paid' with txn '" + transactionId + "'");
                    } catch (Exception e) {
                        System.out.println("ERROR: DB save failed - " + e.getMessage());
                        e.printStackTrace();
                    }
                } else {
                    System.out.println("ERROR: No matching pending order or amount mismatch for '" + orderId + "' (expected: " + (info != null ? info.amount : "null") + ")");
                }
            } else {
                System.out.println("ERROR: No orderId found in content/description/reference");
            }
        } else {
            System.out.println("WARNING: Not success status/transferType - '" + status + "'");
        }

        // Response 200 OK theo docs
        response.setStatus(HttpServletResponse.SC_OK);
        response.getWriter().write("{\"success\": true}");
        System.out.println("=== Webhook END (200 OK) ===");
    }

    // Helper method để convert byte[] to hex string lowercase
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    // Extract orderId từ content/description/reference bằng regex linh hoạt
    private String extractOrderId(String content, String description, String reference) {
        String fullText = content + " " + description + " " + reference;
        System.out.println("Full text for extract: '" + fullText + "'");
        
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("Booking\\s*#?\\s*([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})");
        java.util.regex.Matcher matcher = pattern.matcher(fullText);
        if (matcher.find()) {
            String potentialId = matcher.group(1);
            System.out.println("Extracted orderId: '" + potentialId + "'");
            return potentialId;
        }
        System.out.println("No matching orderId found");
        return null;
    }
}