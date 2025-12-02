package com.dathihi.payment.service;

import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.entity.Payment;
import com.dathihi.payment.repository.PaymentRepository;
import com.dathihi.payment.service.gateway.PaymentGatewayFactory;
import com.dathihi.payment.service.gateway.PaymentGatewayService;
import com.dathihi.payment.service.IdempotencyService;
import com.dathihi.payment.service.PaymentEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessingService {

    private final PaymentRepository paymentRepository;
    private final PaymentGatewayFactory gatewayFactory;
    private final IdempotencyService idempotencyService;
    private final PaymentEventPublisher eventPublisher;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.payment.success-url}")
    private String successUrl;

    @Value("${app.payment.failure-url}")
    private String failureUrl;

    @Value("${app.payment.cancel-url}")
    private String cancelUrl;

    /**
     * Xử lý payment request với idempotency và distributed locking
     */
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request, String userId) {
        log.info("Processing payment for user: {}, amount: {} {}", userId, request.getAmount(), request.getCurrency());

        try {
            // Validate request
            validatePaymentRequest(request);

            // Tạo idempotent request
            com.dathihi.payment.dto.IdempotentPaymentRequest idempotentRequest =
                    com.dathihi.payment.dto.IdempotentPaymentRequest.from(request, userId);

            // Nếu có yêu cầu xử lý ngay lập tức (admin hoặc high priority)
            if (idempotentRequest.getProcessImmediately()) {
                log.info("Processing payment immediately for user: {}, priority: {}", userId, idempotentRequest.getPriority());
                return processPaymentImmediate(idempotentRequest, userId);
            }

            // Xử lý với queue và idempotency
            return paymentQueueService.processPaymentWithIdempotency(idempotentRequest, userId);

        } catch (Exception e) {
            log.error("Payment processing failed for user: {}", userId, e);

            // Create failed payment record
            Payment failedPayment = createFailedPayment(request, userId, e.getMessage());
            eventPublisher.publishPaymentFailed(failedPayment, e.getMessage());

            return PaymentResponse.failedPayment(failedPayment.getId(), e.getMessage());
        }
    }

    /**
     * Xử lý payment ngay lập tức (bypass queue) - cho admin hoặc high priority
     */
    @Transactional
    public PaymentResponse processPaymentImmediate(
            com.dathihi.payment.dto.IdempotentPaymentRequest request, String userId) {

        String lockKey = idempotencyService.generateLockKey("payment", userId, request.getPaymentMethodId());
        String lockValue = idempotencyService.generateLockValue();

        try {
            boolean lockAcquired = idempotencyService.acquireLock(
                    lockKey, lockValue, java.time.Duration.ofMinutes(2));

            if (!lockAcquired) {
                log.warn("Could not acquire lock for user: {}, payment method: {}", userId, request.getPaymentMethodId());
                return PaymentResponse.failedPayment(null, "Payment processing in progress. Please try again later.");
            }

            // Kiểm tra idempotency
            if (idempotencyService.isRequestProcessed(request.getIdempotencyKey())) {
                log.info("Request already processed for idempotency key: {}", request.getIdempotencyKey());
                PaymentResponse existingResponse = idempotencyService.getIdempotentResponse(request.getIdempotencyKey());
                return existingResponse;
            }

            // Xử lý payment ngay lập tức
            PaymentRequest paymentRequest = convertToPaymentRequest(request);
            PaymentResponse response = processPaymentInternal(paymentRequest, userId);

            // Lưu response cho idempotency (24 giờ)
            idempotencyService.saveIdempotentResponse(request.getIdempotencyKey(), response);

            // Publish event
            if (response.getStatus() == Payment.PaymentStatus.COMPLETED) {
                eventPublisher.publishPaymentCompleted(response, null);
            } else if (response.getStatus() == Payment.PaymentStatus.FAILED) {
                eventPublisher.publishPaymentFailed(response, "Immediate processing failed");
            }

            return response;

        } catch (Exception e) {
            log.error("Error in immediate payment processing", e);
            return PaymentResponse.failedPayment(null, "Payment processing failed: " + e.getMessage());
        } finally {
            idempotencyService.releaseLock(lockKey, lockValue);
        }
    }

    /**
     * Xử lý payment từ queue với idempotency
     */
    @Transactional
    public CompletableFuture<PaymentResponse> processPaymentWithIdempotency(
            com.dathihi.payment.dto.IdempotentPaymentRequest request, String userId) {

        return paymentQueueService.processPaymentWithIdempotency(request, userId)
                .thenApply(response -> {
                    if (response != null) {
                        // Update payment record
                        updatePaymentFromResponse(response);

                        // Publish event
                        if (response.getStatus() == Payment.PaymentStatus.COMPLETED) {
                            eventPublisher.publishPaymentCompleted(response, null);
                        } else if (response.getStatus() == Payment.PaymentStatus.FAILED) {
                            eventPublisher.publishPaymentFailed(response, "Queue processing failed");
                        }

                        // Lưu response cho idempotency
                        idempotencyService.saveIdempotentResponse(request.getIdempotencyKey(), response);
                    }
                    return response;
                })
                .exceptionally(e -> {
                    log.error("Error in payment processing with idempotency", e);
                    return PaymentResponse.failedPayment(null, "Payment processing failed: " + e.getMessage());
                });
    }

    /**
     * Xử lý payment từ queue
     */
    @Transactional
    public PaymentResponse processPaymentFromQueue(String userId, String queueItemId) {
        log.info("Processing payment from queue for user: {}, item: {}", userId, queueItemId);

        try {
            // Lấy request từ queue
            com.dathihi.payment.dto.IdempotentPaymentRequest request = paymentQueueService.dequeueUserPayment(userId);

            if (request == null) {
                return PaymentResponse.failedPayment(null, "Invalid payment request in queue");
            }

            // Kiểm tra request hash để detect thay đổi
            if (request.getRequestHash() != null && !isValidRequestHash(request)) {
                return PaymentResponse.failedPayment(null, "Request has been modified");
            }

            // Xử lý payment
            PaymentRequest paymentRequest = convertToPaymentRequest(request);
            PaymentResponse response = processPaymentInternal(paymentRequest, userId);

            return response;

        } catch (Exception e) {
            log.error("Error processing payment from queue for user: {}, item: {}", userId, queueItemId, e);
            return PaymentResponse.failedPayment(null, "Queue processing failed: " + e.getMessage());
        }
    }

    @Transactional
    public PaymentResponse verifyPayment(String gatewayTransactionId) {
        log.info("Verifying payment: {}", gatewayTransactionId);

        try {
            // Find payment record
            Payment payment = paymentRepository.findByGatewayTransactionId(gatewayTransactionId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));

            // Get gateway service
            PaymentGatewayService gatewayService = gatewayFactory.getGatewayService(payment.getGateway());

            // Verify payment with gateway
            PaymentResponse verificationResponse = gatewayService.verifyPayment(gatewayTransactionId);

            // Update payment based on verification
            if (verificationResponse.getStatus() == Payment.PaymentStatus.COMPLETED) {
                payment.setStatus(Payment.PaymentStatus.COMPLETED);
                payment.setProcessedAt(LocalDateTime.now());
                payment.setGatewayResponse(verificationResponse.getGatewayResponse().toString());

                eventPublisher.publishPaymentCompleted(verificationResponse, null);
            } else if (verificationResponse.getStatus() == Payment.PaymentStatus.FAILED) {
                payment.setStatus(Payment.PaymentStatus.FAILED);
                payment.setFailureReason(verificationResponse.getFailureReason());
                payment.setGatewayResponse(verificationResponse.getGatewayResponse().toString());

                eventPublisher.publishPaymentFailed(payment, verificationResponse.getFailureReason());
            }

            paymentRepository.save(payment);
            return PaymentResponse.of(payment);

        } catch (Exception e) {
            log.error("Payment verification failed for transaction: {}", gatewayTransactionId, e);
            return PaymentResponse.failedPayment(null, "Verification failed: " + e.getMessage());
        }
    }

    @Transactional
    public PaymentResponse processRefund(Long paymentId, BigDecimal refundAmount, String reason, String userId) {
        log.info("Processing refund for payment: {}, amount: {}, reason: {}", paymentId, refundAmount, reason);

        try {
            // Find payment record
            Payment payment = paymentRepository.findById(paymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));

            // Validate refund
            validateRefund(payment, refundAmount);

            // Get gateway service
            PaymentGatewayService gatewayService = gatewayFactory.getGatewayService(payment.getGateway());

            // Process refund
            PaymentResponse refundResponse = gatewayService.processRefund(paymentId, refundAmount, reason);

            // Update payment record
            payment.setRefundAmount(refundResponse.getRefundAmount());
            payment.setRefundStatus(refundResponse.getRefundStatus());
            payment.setRefundedAt(refundResponse.getRefundedAt());

            paymentRepository.save(payment);

            // Publish refund event
            eventPublisher.publishPaymentRefunded(refundResponse);

            return PaymentResponse.of(payment);

        } catch (Exception e) {
            log.error("Refund processing failed for payment: {}", paymentId, e);
            return PaymentResponse.failedPayment(paymentId, "Refund failed: " + e.getMessage());
        }
    }

    // Private helper methods
    private void validatePaymentRequest(PaymentRequest request) {
        if (request.getAmount().compareTo(BigDecimal.valueOf(0.01)) < 0) {
            throw new IllegalArgumentException("Amount must be at least 0.01");
        }
        if (request.getAmount().compareTo(BigDecimal.valueOf(1000000)) > 0) {
            throw new IllegalArgumentException("Amount exceeds maximum limit");
        }
        if (request.getPaymentMethodId() == null || request.getPaymentMethodId().trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method ID is required");
        }
    }

    private PaymentRequest convertToPaymentRequest(com.dathihi.payment.dto.IdempotentPaymentRequest request) {
        return PaymentRequest.builder()
                .paymentMethodId(request.getPaymentMethodId())
                .gateway(request.getGateway())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentType(request.getPaymentType())
                .description(request.getDescription())
                .referenceId(request.getReferenceId())
                .referenceType(request.getReferenceType())
                .returnUrl(request.getReturnUrl())
                .cancelUrl(request.getCancelUrl())
                .customerInfo(request.getCustomerInfo())
                .metadata(request.getMetadata())
                .build();
    }

    private Payment createInitialPayment(PaymentRequest request, String userId) {
        return Payment.builder()
                .userId(userId)
                .paymentMethodId(request.getPaymentMethodId())
                .gateway(request.getGateway())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(Payment.PaymentStatus.PENDING)
                .paymentType(request.getPaymentType())
                .description(request.getDescription())
                .referenceId(request.getReferenceId())
                .referenceType(request.getReferenceType())
                .gatewayTransactionId(generateGatewayTransactionId())
                .metadata(createMetadata(request))
                .build();
    }

    private Payment createFailedPayment(PaymentRequest request, String userId, String errorMessage) {
        return Payment.builder()
                .userId(userId)
                .paymentMethodId(request.getPaymentMethodId())
                .gateway(request.getGateway())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(Payment.PaymentStatus.FAILED)
                .paymentType(request.getPaymentType())
                .description(request.getDescription())
                .failureReason(errorMessage)
                .metadata(createMetadata(request))
                .build();
    }

    private void updatePaymentFromGatewayResponse(Payment payment, PaymentResponse gatewayResponse) {
        if (gatewayResponse.getGatewayTransactionId() != null) {
            payment.setGatewayTransactionId(gatewayResponse.getGatewayTransactionId());
        }
        if (gatewayResponse.getStatus() != null) {
            payment.setStatus(gatewayResponse.getStatus());
        }
        if (gatewayResponse.getGatewayResponse() != null) {
            payment.setGatewayResponse(gatewayResponse.getGatewayResponse().toString());
        }
        if (gatewayResponse.getProcessedAt() != null) {
            payment.setProcessedAt(gatewayResponse.getProcessedAt());
        }
    }

    private void updatePaymentFromResponse(Payment payment, PaymentResponse response) {
        if (response.getGatewayTransactionId() != null) {
            payment.setGatewayTransactionId(response.getGatewayTransactionId());
        }
        if (response.getStatus() != null) {
            payment.setStatus(response.getStatus());
        }
        if (response.getProcessedAt() != null) {
            payment.setProcessedAt(response.getProcessedAt());
        }
    }

    private String generateGatewayTransactionId() {
        return "txn_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String createMetadata(PaymentRequest request) {
        StringBuilder metadata = new StringBuilder();
        metadata.append("User ID: current_user"); // Would get from security context
        if (request.getReferenceId() != null) {
            metadata.append(", Reference ID: ").append(request.getReferenceId());
        }
        if (request.getReferenceType() != null) {
            metadata.append(", Reference Type: ").append(request.getReferenceType());
        }
        return metadata.toString();
    }

    private void validateRefund(Payment payment, BigDecimal refundAmount) {
        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new IllegalArgumentException("Only completed payments can be refunded");
        }
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Refund amount must be positive");
        }
        if (refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("Refund amount cannot exceed original payment amount");
        }
    }

    private void updatePaymentFromGatewayResponse(Payment payment, PaymentResponse gatewayResponse) {
        if (gatewayResponse.getGatewayTransactionId() != null) {
            payment.setGatewayTransactionId(gatewayResponse.getGatewayTransactionId());
        }
        if (gatewayResponse.getStatus() != null) {
            payment.setStatus(gatewayResponse.getStatus());
        }
        if (gatewayResponse.getGatewayResponse() != null) {
            payment.setGatewayResponse(gatewayResponse.getGatewayResponse().toString());
        }
        if (gatewayResponse.getProcessedAt() != null) {
            payment.setProcessedAt(gatewayResponse.getProcessedAt());
        }
    }

    private void updatePaymentFromResponse(Payment payment, PaymentResponse response) {
        if (response.getGatewayTransactionId() != null) {
            payment.setGatewayTransactionId(response.getGatewayTransactionId());
        }
        if (response.getStatus() != null) {
            payment.setStatus(response.getStatus());
        }
        if (response.getProcessedAt() != null) {
            payment.setProcessedAt(response.getProcessedAt());
        }
    }

    private void publishPaymentEvent(Payment payment, String eventType) {
        try {
            java.util.Map<String, Object> event = java.util.Map.of(
                    "eventType", eventType,
                    "paymentId", payment.getId(),
                    "gatewayTransactionId", payment.getGatewayTransactionId(),
                    "userId", payment.getUserId(),
                    "amount", payment.getAmount(),
                    "currency", payment.getCurrency(),
                    "status", payment.getStatus(),
                    "gateway", payment.getGateway(),
                    "paymentType", payment.getPaymentType(),
                    "description", payment.getDescription(),
                    "timestamp", LocalDateTime.now(),
                    "metadata", payment.getMetadata(),
                    "createdAt", payment.getCreatedAt()
            );

            kafkaTemplate.send("payment.events", event);
            log.info("Published payment event: {} for payment: {}", eventType, payment.getId());

        } catch (Exception e) {
            log.error("Failed to publish payment event: {}", eventType, e);
        }
    }
}