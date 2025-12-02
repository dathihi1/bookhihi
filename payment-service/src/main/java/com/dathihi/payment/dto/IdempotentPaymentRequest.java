package com.dathihi.payment.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IdempotentPaymentRequest extends PaymentRequest {

    /**
     * Idempotency key để đảm bảo request được xử lý đúng 1 lần
     * Format: payment:{user_id}:{amount}:{currency}:{timestamp}
     */
    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255, message = "Idempotency key must not exceed 255 characters")
    private String idempotencyKey;

    /**
     * Timeout cho idempotency key (phút)
     */
    @Min(value = 1, message = "Timeout must be at least 1 minute")
    @Max(value = 30, message = "Timeout must not exceed 30 minutes")
    private Integer idempotencyTimeoutMinutes = 10;

    /**
     * Client request timestamp để detect duplicate
     */
    private Long clientTimestamp;

    /**
     * Request hash để detect thay đổi
     */
    private String requestHash;

    /**
     * Skip queue processing và xử lý trực tiếp
     */
    private Boolean processImmediately = false;

    /**
     * Priority cho queue processing
     */
    private Integer priority = 5; // 1 = cao nhất, 10 = thấp nhất

    public static IdempotentPaymentRequest from(PaymentRequest paymentRequest, String userId) {
        return IdempotentPaymentRequest.builder()
                .paymentMethodId(paymentRequest.getPaymentMethodId())
                .gateway(paymentRequest.getGateway())
                .amount(paymentRequest.getAmount())
                .currency(paymentRequest.getCurrency())
                .paymentType(paymentRequest.getPaymentType())
                .description(paymentRequest.getDescription())
                .referenceId(paymentRequest.getReferenceId())
                .referenceType(paymentRequest.getReferenceType())
                .returnUrl(paymentRequest.getReturnUrl())
                .cancelUrl(paymentRequest.getCancelUrl())
                .customerInfo(paymentRequest.getCustomerInfo())
                .metadata(paymentRequest.getMetadata())
                .idempotencyKey(generateIdempotencyKey(userId, paymentRequest))
                .clientTimestamp(System.currentTimeMillis())
                .requestHash(generateRequestHash(paymentRequest))
                .build();
    }

    private static String generateIdempotencyKey(String userId, PaymentRequest request) {
        // Generate key dựa trên user, amount, currency, và timestamp
        return String.format("payment:%s:%s:%s:%s:%d",
                userId,
                request.getAmount().toString(),
                request.getCurrency(),
                System.currentTimeMillis());
    }

    private static String generateRequestHash(PaymentRequest request) {
        // Tạo hash của request để detect sự thay đổi
        String hashInput = String.format("%s|%s|%s|%s|%s|%s",
                request.getPaymentMethodId(),
                request.getGateway(),
                request.getAmount().toString(),
                request.getCurrency(),
                request.getPaymentType(),
                request.getDescription());

        return org.apache.commons.codec.digest.DigestUtils.md5Hex(hashInput);
    }
}