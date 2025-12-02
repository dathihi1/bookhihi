package com.dathihi.payment.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    private Long paymentId;
    private String gatewayTransactionId;
    private String transactionId;
    private BigDecimal amount;
    private String currency;
    private Payment.PaymentStatus status;
    private Payment.PaymentType paymentType;
    private Payment.PaymentGateway gateway;
    private String description;
    private String metadata;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    // Payment URLs for web payments
    private String paymentUrl;
    private String returnUrl;
    private String cancelUrl;

    // Additional information
    private Map<String, Object> additionalInfo;
    private String clientSecret; // For Stripe payment intents
    private String qrCodeUrl; // For VNPay/MoMo

    // Refund information
    private BigDecimal refundAmount;
    private Payment.RefundStatus refundStatus;
    private LocalDateTime refundedAt;

    // Gateway specific data
    private GatewayResponse gatewayResponse;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GatewayResponse {
        private String gateway;
        private String rawResponse;
        private Map<String, Object> responseData;
        private Boolean success;
        private String errorCode;
        private String errorMessage;
        private LocalDateTime processedAt;
    }

    // Factory methods for common responses
    public static PaymentResponse of(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .paymentType(payment.getPaymentType())
                .gateway(payment.getGateway())
                .description(payment.getDescription())
                .metadata(payment.getMetadata())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .processedAt(payment.getProcessedAt())
                .refundAmount(payment.getRefundAmount())
                .refundStatus(payment.getRefundStatus())
                .refundedAt(payment.getRefundedAt())
                .build();
    }

    public static PaymentResponse pendingPayment(Long paymentId, String paymentUrl) {
        return PaymentResponse.builder()
                .paymentId(paymentId)
                .status(Payment.PaymentStatus.PENDING)
                .paymentUrl(paymentUrl)
                .build();
    }

    public static PaymentResponse processingPayment(Long paymentId, String transactionId) {
        return PaymentResponse.builder()
                .paymentId(paymentId)
                .transactionId(transactionId)
                .status(Payment.PaymentStatus.PROCESSING)
                .build();
    }

    public static PaymentResponse completedPayment(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .transactionId(generateTransactionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(Payment.PaymentStatus.COMPLETED)
                .paymentType(payment.getPaymentType())
                .gateway(payment.getGateway())
                .processedAt(LocalDateTime.now())
                .build();
    }

    public static PaymentResponse failedPayment(Long paymentId, String failureReason) {
        return PaymentResponse.builder()
                .paymentId(paymentId)
                .status(Payment.PaymentStatus.FAILED)
                .failureReason(failureReason)
                .processedAt(LocalDateTime.now())
                .build();
    }

    private static String generateTransactionId() {
        return "txn_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
    }
}