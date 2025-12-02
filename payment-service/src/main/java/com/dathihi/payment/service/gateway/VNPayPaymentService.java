package com.dathihi.payment.service.gateway;

import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.entity.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class VNPayPaymentService implements PaymentGatewayService {

    @Value("${payment.gateways.vn-pay.tmn-code}")
    private String tmnCode;

    @Value("${payment.gateways.vn-pay.hash-secret}")
    private String hashSecret;

    @Value("${payment.gateways.vn-pay.payment-url}")
    private String paymentUrl;

    @Value("${payment.gateways.vn-pay.api-url}")
    private String apiUrl;

    private final RestTemplate restTemplate;

    public VNPayPaymentService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public PaymentResponse processPayment(PaymentRequest request) {
        try {
            log.info("Processing VNPay payment for amount: {} {}", request.getAmount(), request.getCurrency());

            String transactionId = generateTransactionId();
            Map<String, String> paymentData = createVNPayPaymentData(transactionId, request);
            String secureHash = generateSecureHash(paymentData);

            // Add secure hash to payment data
            paymentData.put("vnp_SecureHash", secureHash);

            // Build payment URL
            String vnPayUrl = buildPaymentUrl(paymentData);

            return PaymentResponse.pendingPayment(null, vnPayUrl);

        } catch (Exception e) {
            log.error("VNPay payment processing failed", e);
            return PaymentResponse.failedPayment(null, "VNPay error: " + e.getMessage());
        }
    }

    @Override
    public PaymentResponse verifyPayment(String gatewayTransactionId) {
        try {
            log.info("Verifying VNPay payment: {}", gatewayTransactionId);

            Map<String, String> response = queryVNPayTransaction(gatewayTransactionId);

            if (response == null || response.isEmpty()) {
                return PaymentResponse.failedPayment(null, "Transaction not found");
            }

            String responseCode = response.get("vnp_ResponseCode");
            if ("00".equals(responseCode)) {
                BigDecimal amount = new BigDecimal(response.get("vnp_Amount")).divide(BigDecimal.valueOf(100));
                return PaymentResponse.builder()
                        .gatewayTransactionId(gatewayTransactionId)
                        .amount(amount)
                        .currency(response.get("vnp_Currency"))
                        .status(Payment.PaymentStatus.COMPLETED)
                        .transactionId(response.get("vnp_TransactionNo"))
                        .build();
            } else {
                return PaymentResponse.failedPayment(null, "Payment failed with code: " + responseCode);
            }

        } catch (Exception e) {
            log.error("VNPay payment verification failed", e);
            return PaymentResponse.failedPayment(null, "Verification failed: " + e.getMessage());
        }
    }

    @Override
    public PaymentResponse processRefund(Long paymentId, BigDecimal refundAmount, String reason) {
        try {
            log.info("Processing VNPay refund for payment: {}, amount: {}", paymentId, refundAmount);

            // VNPay refund implementation (Note: VNPay refund API may require specific setup)
            Map<String, String> refundData = createVNPayRefundData(paymentId, refundAmount, reason);
            String secureHash = generateSecureHash(refundData);

            refundData.put("vnp_SecureHash", secureHash);

            // Call VNPay refund API
            String response = restTemplate.postForObject(apiUrl + "/refund", refundData, String.class);

            // Parse response and create refund status
            boolean success = response.contains("00"); // Simplified check

            return PaymentResponse.builder()
                    .paymentId(paymentId)
                    .refundAmount(refundAmount)
                    .refundStatus(success ? Payment.RefundStatus.COMPLETED : Payment.RefundStatus.FAILED)
                    .build();

        } catch (Exception e) {
            log.error("VNPay refund processing failed", e);
            return PaymentResponse.failedPayment(paymentId, "Refund failed: " + e.getMessage());
        }
    }

    @Override
    public String createPaymentMethod(PaymentMethodRequest request, String userId) {
        log.info("VNPay payment method creation not supported");
        throw new UnsupportedOperationException("VNPay does not support payment method creation");
    }

    @Override
    public boolean deletePaymentMethod(String gatewayMethodId, String userId) {
        log.info("VNPay payment method deletion not supported");
        return false;
    }

    @Override
    public PaymentResponse handleWebhook(String payload, String signature) {
        try {
            log.info("Handling VNPay webhook");

            // Parse VNPay response
            Map<String, String[]> parameterMap = parseQueryString(payload);
            Map<String, String> response = new HashMap<>();

            for (Map.Entry<String, String[]> entry : parameterMap.entrySet()) {
                if (entry.getValue() != null && entry.getValue().length > 0) {
                    response.put(entry.getKey(), entry.getValue()[0]);
                }
            }

            String receivedHash = response.get("vnp_SecureHash");
            String calculatedHash = calculateResponseHash(response);

            if (!receivedHash.equals(calculatedHash)) {
                log.error("Invalid VNPay webhook signature");
                return PaymentResponse.failedPayment(null, "Invalid signature");
            }

            String responseCode = response.get("vnp_ResponseCode");
            String transactionId = response.get("vnp_TxnRef");

            if ("00".equals(responseCode)) {
                BigDecimal amount = new BigDecimal(response.get("vnp_Amount")).divide(BigDecimal.valueOf(100));
                return PaymentResponse.builder()
                        .gatewayTransactionId(transactionId)
                        .amount(amount)
                        .currency(response.get("vnp_Currency"))
                        .status(Payment.PaymentStatus.COMPLETED)
                        .transactionId(response.get("vnp_TransactionNo"))
                        .build();
            } else {
                return PaymentResponse.failedPayment(null, "Payment failed with code: " + responseCode);
            }

        } catch (Exception e) {
            log.error("VNPay webhook processing failed", e);
            return PaymentResponse.failedPayment(null, "Webhook processing failed: " + e.getMessage());
        }
    }

    @Override
    public List<Payment.PaymentType> getSupportedPaymentTypes() {
        return Arrays.asList(
                Payment.PaymentType.ONE_TIME_PAYMENT,
                Payment.PaymentType.SUBSCRIPTION_PAYMENT
        );
    }

    @Override
    public boolean isGatewayAvailable() {
        try {
            // Simple health check to VNPay
            restTemplate.getForObject(apiUrl + "/health", String.class);
            return true;
        } catch (Exception e) {
            log.warn("VNPay gateway availability check failed", e);
            return false;
        }
    }

    @Override
    public GatewayInfo getGatewayInfo() {
        return new GatewayInfo(
                "VNPAY",
                "VNPay",
                "3.0",
                Arrays.asList("online_banking", "credit_card", "debit_card"),
                Arrays.asList("VND"),
                "/api/v1/gateways/vnpay/logo.png",
                isGatewayAvailable()
        );
    }

    @Override
    public Page<Payment> getTransactionHistory(String userId, Pageable pageable) {
        // Implementation would query payment repository with VNPay filter
        return null; // To be implemented
    }

    // Private helper methods
    private Map<String, String> createVNPayPaymentData(String transactionId, PaymentRequest request) {
        Map<String, String> data = new HashMap<>();

        data.put("vnp_Version", "2.1.0");
        data.put("vnp_Command", "pay");
        data.put("vnp_TmnCode", tmnCode);
        data.put("vnp_Amount", request.getAmount().multiply(BigDecimal.valueOf(100)).toString());
        data.put("vnp_CurrCode", request.getCurrency());
        data.put("vnp_TxnRef", transactionId);
        data.put("vnp_OrderInfo", encode(request.getDescription()));
        data.put("vnp_OrderType", "250000"); // Other payment type
        data.put("vnp_Locale", "vn");
        data.put("vnp_ReturnUrl", request.getReturnUrl());
        data.put("vnp_IpAddr", "127.0.0.1"); // Should get from request
        data.put("vnp_CreateDate", getCurrentVNPayTime());

        return data;
    }

    private Map<String, String> createVNPayRefundData(Long paymentId, BigDecimal refundAmount, String reason) {
        Map<String, String> data = new HashMap<>();

        data.put("vnp_Version", "2.1.0");
        data.put("vnp_Command", "refund");
        data.put("vnp_TmnCode", tmnCode);
        data.put("vnp_Amount", refundAmount.multiply(BigDecimal.valueOf(100)).toString());
        data.put("vnp_TxnRef", paymentId.toString());
        data.put("vnp_OrderInfo", encode("Refund: " + reason));
        data.put("vnp_CreateDate", getCurrentVNPayTime());

        return data;
    }

    private String generateSecureHash(Map<String, String> data) {
        try {
            List<String> fieldNames = new ArrayList<>(data.keySet());
            Collections.sort(fieldNames);

            StringBuilder hashData = new StringBuilder();
            for (String fieldName : fieldNames) {
                if (!"vnp_SecureHash".equals(fieldName) && data.get(fieldName) != null && !data.get(fieldName).isEmpty()) {
                    hashData.append(fieldName).append("=").append(data.get(fieldName));
                    if (fieldNames.indexOf(fieldName) < fieldNames.size() - 1) {
                        hashData.append("&");
                    }
                }
            }

            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(hashData.toString().getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();

            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }

            return sb.toString().toUpperCase();
        } catch (Exception e) {
            log.error("Error generating VNPay hash", e);
            return null;
        }
    }

    private String calculateResponseHash(Map<String, String> response) {
        // Remove hash field and calculate hash of response
        Map<String, String> hashData = new HashMap<>(response);
        hashData.remove("vnp_SecureHash");

        return generateSecureHash(hashData);
    }

    private String buildPaymentUrl(Map<String, String> paymentData) {
        StringBuilder url = new StringBuilder(paymentUrl);
        url.append("?");

        boolean firstParam = true;
        for (Map.Entry<String, String> entry : paymentData.entrySet()) {
            if (!firstParam) {
                url.append("&");
            }
            url.append(entry.getKey()).append("=").append(entry.getValue());
            firstParam = false;
        }

        return url.toString();
    }

    private Map<String, String> queryVNPayTransaction(String transactionId) {
        try {
            Map<String, String> queryData = new HashMap<>();
            queryData.put("vnp_Version", "2.1.0");
            queryData.put("vnp_Command", "querydr");
            queryData.put("vnp_TmnCode", tmnCode);
            queryData.put("vnp_TxnRef", transactionId);
            queryData.put("vnp_CreateDate", getCurrentVNPayTime());

            String secureHash = generateSecureHash(queryData);
            queryData.put("vnp_SecureHash", secureHash);

            String queryString = buildPaymentUrl(queryData);
            String response = restTemplate.getForObject(queryString, String.class);

            return parseQueryString(response);
        } catch (Exception e) {
            log.error("Error querying VNPay transaction", e);
            return null;
        }
    }

    private String getCurrentVNPayTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        return sdf.format(new Date());
    }

    private String encode(String input) {
        try {
            return java.net.URLEncoder.encode(input, "UTF-8");
        } catch (Exception e) {
            return input;
        }
    }

    private Map<String, String> parseQueryString(String queryString) {
        Map<String, String> result = new HashMap<>();
        if (queryString == null || queryString.isEmpty()) {
            return result;
        }

        String[] pairs = queryString.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=");
            if (keyValue.length > 1) {
                try {
                    result.put(keyValue[0], java.net.URLDecoder.decode(keyValue[1], "UTF-8"));
                } catch (Exception e) {
                    result.put(keyValue[0], keyValue[1]);
                }
            } else if (keyValue.length == 1) {
                result.put(keyValue[0], "");
            }
        }

        return result;
    }

    private String generateTransactionId() {
        return "vnp_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
    }
}