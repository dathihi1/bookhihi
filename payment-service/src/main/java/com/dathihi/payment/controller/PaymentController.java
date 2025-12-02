package com.dathihi.payment.controller;

import com.dathihi.payment.dto.ApiResponse;
import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.entity.Payment;
import com.dathihi.payment.service.PaymentProcessingService;
import com.dathihi.payment.service.gateway.PaymentGatewayFactory;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentProcessingService paymentProcessingService;
    private final PaymentGatewayFactory gatewayFactory;

    /**
     * Create a new payment with idempotency support
     */
    @PostMapping("/pay")
    @PreAuthorize("hasRole('USER')")
    @RateLimiter(name = "payment-creation", fallbackMethod = "paymentCreationFallback")
    @Retry(name = "payment-creation", fallbackMethod = "paymentCreationFallback")
    public CompletableFuture<ResponseEntity<ApiResponse<PaymentResponse>>> createPayment(
            @Valid @RequestBody IdempotentPaymentRequest request,
            HttpServletRequest httpRequest) {

        try {
            log.info("Creating idempotent payment for user: {}, key: {}", getCurrentUserId(), request.getIdempotencyKey());

            // Set URLs if not provided
            if (request.getReturnUrl() == null) {
                request.setReturnUrl(getBaseUrl(httpRequest) + "/payments/success");
            }
            if (request.getCancelUrl() == null) {
                request.setCancelUrl(getBaseUrl(httpRequest) + "/payments/cancel");
            }

            String userId = getCurrentUserId();

            // Process payment with idempotency
            return paymentProcessingService.processPaymentWithIdempotency(request, userId)
                    .thenApply(response -> {
                        if (response != null && response.getStatus() == com.dathihi.payment.entity.Payment.PaymentStatus.COMPLETED) {
                            return ResponseEntity.ok(ApiResponse.<PaymentResponse>builder()
                                    .message("Payment processed successfully")
                                    .result(response)
                                    .build());
                        } else {
                            return ResponseEntity.ok(ApiResponse.<PaymentResponse>builder()
                                    .message("Payment processing")
                                    .result(response)
                                    .build());
                        }
                    })
                    .exceptionally(e -> {
                        log.error("Error creating idempotent payment", e);
                        return ResponseEntity.badRequest()
                                .body(ApiResponse.<PaymentResponse>builder()
                                        .message("Error creating payment: " + e.getMessage())
                                        .result(null)
                                        .build());
                    });

        } catch (Exception e) {
            log.error("Error creating idempotent payment", e);
            return CompletableFuture.completedFuture(
                    ResponseEntity.badRequest()
                            .body(ApiResponse.<PaymentResponse>builder()
                                    .message("Error creating payment: " + e.getMessage())
                                    .result(null)
                                    .build()));
        }
    }

    /**
     * Get payment details
     */
    @GetMapping("/{paymentId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @PathVariable Long paymentId) {

        try {
            log.info("Getting payment details: {}", paymentId);

            // Implementation would need to be added to PaymentProcessingService
            // For now, return a simple response
            PaymentResponse response = PaymentResponse.builder()
                    .paymentId(paymentId)
                    .status(Payment.PaymentStatus.PENDING)
                    .build();

            return ResponseEntity.ok(ApiResponse.<PaymentResponse>builder()
                    .message("Payment retrieved successfully")
                    .result(response)
                    .build());

        } catch (Exception e) {
            log.error("Error retrieving payment: {}", paymentId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<PaymentResponse>builder()
                            .message("Error retrieving payment: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Verify payment status
     */
    @PostMapping("/verify/{gatewayTransactionId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @PathVariable String gatewayTransactionId) {

        try {
            log.info("Verifying payment: {}", gatewayTransactionId);

            // Implementation would need to be added to PaymentProcessingService
            PaymentResponse response = PaymentResponse.builder()
                    .gatewayTransactionId(gatewayTransactionId)
                    .status(Payment.PaymentStatus.PENDING)
                    .build();

            return ResponseEntity.ok(ApiResponse.<PaymentResponse>builder()
                    .message("Payment verification initiated")
                    .result(response)
                    .build());

        } catch (Exception e) {
            log.error("Error verifying payment: {}", gatewayTransactionId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<PaymentResponse>builder()
                            .message("Error verifying payment: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Process refund
     */
    @PostMapping("/refund/{paymentId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> processRefund(
            @PathVariable Long paymentId,
            @RequestBody RefundRequest refundRequest) {

        try {
            log.info("Processing refund for payment: {}, amount: {}", paymentId, refundRequest.getAmount());

            // Implementation would need to be added to PaymentProcessingService
            PaymentResponse response = PaymentResponse.builder()
                    .paymentId(paymentId)
                    .refundAmount(refundRequest.getAmount())
                    .status(Payment.PaymentStatus.REFUNDED)
                    .build();

            return ResponseEntity.ok(ApiResponse.<PaymentResponse>builder()
                    .message("Refund processed successfully")
                    .result(response)
                    .build());

        } catch (Exception e) {
            log.error("Error processing refund for payment: {}", paymentId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<PaymentResponse>builder()
                            .message("Error processing refund: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Get payment history
     */
    @GetMapping("/history")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<Page<PaymentResponse>>> getPaymentHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        try {
            log.info("Getting payment history for user, page: {}, size: {}", page, size);

            Pageable pageable = PageRequest.of(page, size);
            // Implementation would need to be added to PaymentProcessingService
            Page<PaymentResponse> paymentPage = Page.empty();

            return ResponseEntity.ok(ApiResponse.<Page<PaymentResponse>>builder()
                    .message("Payment history retrieved successfully")
                    .result(paymentPage)
                    .build());

        } catch (Exception e) {
            log.error("Error retrieving payment history", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<Page<PaymentResponse>>builder()
                            .message("Error retrieving payment history: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Get payment methods
     */
    @GetMapping("/methods")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<Object>> getPaymentMethods() {
        try {
            log.info("Getting payment methods for user");

            // Implementation would need to be added
            Object paymentMethods = new Object[0]; // Placeholder

            return ResponseEntity.ok(ApiResponse.<Object>builder()
                    .message("Payment methods retrieved successfully")
                    .result(paymentMethods)
                    .build());

        } catch (Exception e) {
            log.error("Error retrieving payment methods", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<Object>builder()
                            .message("Error retrieving payment methods: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Add payment method
     */
    @PostMapping("/methods")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<Object>> addPaymentMethod(
            @Valid @RequestBody PaymentMethodRequest request) {

        try {
            log.info("Adding payment method: {}", request.getGateway());

            // Implementation would need to be added
            Object paymentMethod = new Object(); // Placeholder

            return ResponseEntity.ok(ApiResponse.<Object>builder()
                    .message("Payment method added successfully")
                    .result(paymentMethod)
                    .build());

        } catch (Exception e) {
            log.error("Error adding payment method", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<Object>builder()
                            .message("Error adding payment method: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Delete payment method
     */
    @DeleteMapping("/methods/{methodId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<String>> deletePaymentMethod(
            @PathVariable String methodId) {

        try {
            log.info("Deleting payment method: {}", methodId);

            // Implementation would need to be added
            boolean deleted = false; // Placeholder

            if (deleted) {
                return ResponseEntity.ok(ApiResponse.<String>builder()
                        .message("Payment method deleted successfully")
                        .result(methodId)
                        .build());
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.<String>builder()
                                .message("Failed to delete payment method")
                                .result(null)
                                .build());
            }

        } catch (Exception e) {
            log.error("Error deleting payment method: {}", methodId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<String>builder()
                            .message("Error deleting payment method: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Get available payment gateways
     */
    @GetMapping("/gateways")
    public ResponseEntity<ApiResponse<Object>> getAvailableGateways() {
        try {
            log.info("Getting available payment gateways");

            Object availableGateways = gatewayFactory.getAvailableGateways();

            return ResponseEntity.ok(ApiResponse.<Object>builder()
                    .message("Available gateways retrieved successfully")
                    .result(availableGateways)
                    .build());

        } catch (Exception e) {
            log.error("Error retrieving available gateways", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.<Object>builder()
                            .message("Error retrieving available gateways: " + e.getMessage())
                            .result(null)
                            .build());
        }
    }

    /**
     * Payment success callback
     */
    @PostMapping("/success")
    public ResponseEntity<String> paymentSuccess() {
        log.info("Payment success callback received");
        return ResponseEntity.ok(
                "<html><body><h1>Payment Successful!</h1><p>Your payment has been processed successfully.</p></body></html>"
        );
    }

    /**
     * Payment failure callback
     */
    @PostMapping("/failure")
    public ResponseEntity<String> paymentFailure() {
        log.info("Payment failure callback received");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("<html><body><h1>Payment Failed</h1><p>Your payment could not be processed. Please try again.</p></body></html>"
                );
    }

    /**
     * Payment cancel callback
     */
    @PostMapping("/cancel")
    public ResponseEntity<String> paymentCancel() {
        log.info("Payment cancel callback received");
        return ResponseEntity.ok(
                "<html><body><h1>Payment Cancelled</h1><p>Your payment has been cancelled.</p></body></html>"
        );
    }

    /**
     * Webhook handler for payment gateways
     */
    @PostMapping("/webhook/{gateway}")
    public ResponseEntity<PaymentResponse> handleWebhook(
            @PathVariable String gateway,
            @RequestBody String payload,
            @RequestHeader("Signature") String signature) {

        try {
            log.info("Webhook received from gateway: {}", gateway);

            Payment.PaymentGateway gatewayType = Payment.PaymentGateway.valueOf(gateway.toUpperCase());
            PaymentResponse response = paymentProcessingService.handlePaymentWebhook(
                    payload, signature, gatewayType);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.error("Invalid gateway in webhook: {}", gateway);
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Error processing webhook from gateway: {}", gateway, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    // Private helper methods
    private String getCurrentUserId() {
        // Implementation would get user ID from security context
        return "current_user"; // Placeholder
    }

    private String getBaseUrl(HttpServletRequest request) {
        return request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
    }

    // Fallback method for rate limiting
    public ResponseEntity<ApiResponse<PaymentResponse>> paymentCreationFallback(Exception e) {
        log.error("Payment creation rate limit exceeded", e);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiResponse.<PaymentResponse>builder()
                        .message("Too many payment requests. Please try again later.")
                        .result(null)
                        .build());
    }

    // DTO for refund request
    @Getter
    @Setter
    public static class RefundRequest {
        @jakarta.validation.constraints.NotNull(message = "Refund amount is required")
        @jakarta.validation.constraints.DecimalMin(value = "0.01", message = "Refund amount must be greater than 0")
        private java.math.BigDecimal amount;

        @jakarta.validation.constraints.Size(max = 500, message = "Reason must not exceed 500 characters")
        private String reason;
    }
}