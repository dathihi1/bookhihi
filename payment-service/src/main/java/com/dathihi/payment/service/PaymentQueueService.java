package com.dathihi.payment.service;

import com.dathihi.payment.dto.IdempotentPaymentRequest;
import com.dathihi.payment.dto.PaymentRequest;
import com.dathihi.payment.dto.PaymentResponse;
import com.dathihi.payment.service.gateway.PaymentGatewayFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentQueueService {

    private final IdempotencyService idempotencyService;
    private final PaymentGatewayFactory gatewayFactory;
    private final PaymentProcessingService paymentProcessingService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Xử lý payment request với idempotency và distributed locking
     */
    @Async("paymentExecutor")
    public CompletableFuture<PaymentResponse> processPaymentWithIdempotency(
            IdempotentPaymentRequest request, String userId) {

        String lockKey = idempotencyService.generateLockKey("payment", userId, request.getPaymentMethodId());
        String lockValue = idempotencyService.generateLockValue();

        try {
            // Thử acquire lock với timeout
            boolean lockAcquired = idempotencyService.acquireLock(
                    lockKey, lockValue, Duration.ofMinutes(2));

            if (!lockAcquired) {
                log.warn("Could not acquire lock for user: {}, payment method: {}", userId, request.getPaymentMethodId());
                return CompletableFuture.completedFuture(
                        PaymentResponse.failedPayment(null, "Payment processing in progress. Please try again later."));
            }

            // Kiểm tra idempotency
            if (idempotencyService.isRequestProcessed(request.getIdempotencyKey())) {
                log.info("Request already processed for idempotency key: {}", request.getIdempotencyKey());
                PaymentResponse existingResponse = idempotencyService.getIdempotentResponse(request.getIdempotencyKey());
                return CompletableFuture.completedFuture(existingResponse);
            }

            // Xử lý payment
            return CompletableFuture.supplyAsync(() -> {
                try {
                    log.info("Processing payment for user: {} with idempotency: {}", userId, request.getIdempotencyKey());

                    // Chuyển đổi sang PaymentRequest
                    PaymentRequest paymentRequest = convertToPaymentRequest(request);

                    // Xử lý payment
                    PaymentResponse response = paymentProcessingService.processPayment(paymentRequest, userId);

                    // Lưu response cho idempotency (24 giờ)
                    idempotencyService.saveIdempotentResponse(request.getIdempotencyKey(), response);

                    // Publish event
                    publishPaymentEvent(response, "payment.processed");

                    return response;

                } catch (Exception e) {
                    log.error("Error processing payment with idempotency: {}", request.getIdempotencyKey(), e);

                    PaymentResponse errorResponse = PaymentResponse.failedPayment(null, e.getMessage());
                    idempotencyService.saveIdempotentResponse(request.getIdempotencyKey(), errorResponse);

                    return errorResponse;
                } finally {
                    // Release lock
                    idempotencyService.releaseLock(lockKey, lockValue);
                }
            });

        } catch (Exception e) {
            log.error("Error in payment queue processing", e);
            return CompletableFuture.completedFuture(
                    PaymentResponse.failedPayment(null, "System error. Please try again later."));
        }
    }

    /**
     * Thêm payment vào queue để xử lý sau
     */
    @Async("paymentExecutor")
    public CompletableFuture<Void> enqueuePayment(IdempotentPaymentRequest request, String userId) {
        try {
            log.info("Enqueuing payment for user: {} with priority: {}", userId, request.getPriority());

            // Tạo queue key cho user
            String queueKey = idempotencyService.getUserPaymentQueueKey(userId);

            // Validate request trước khi enqueue
            validatePaymentRequest(convertToPaymentRequest(request));

            // Thêm vào Redis queue với priority
            String queueItem = createQueueItem(request);
            redisTemplate.opsForList().rightPush(queueKey, queueItem);

            // Set TTL 30 phút cho queue item
            redisTemplate.expire(queueKey, Duration.ofMinutes(30));

            // Publish queue event
            publishPaymentQueueEvent(userId, "payment.enqueued");

            return CompletableFuture.completedFuture(null);

        } catch (Exception e) {
            log.error("Error enqueuing payment for user: {}", userId, e);
            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * Xử lý payment từ queue với rate limiting
     */
    @Async("paymentQueueProcessor")
    @Scheduled(fixedDelay = 1000) // Process mỗi giây
    public void processPaymentQueue() {
        try {
            // Lấy danh sách users có payment trong queue
            Set<String> userIds = redisTemplate.keys("payment:queue:user:*");

            for (String userKey : userIds) {
                String userId = extractUserIdFromKey(userKey);

                // Rate limiting: tối đa 5 payments/giây cho mỗi user
                if (idempotencyService.getUserQueueSize(userId) >= 5) {
                    log.debug("Rate limit reached for user: {}", userId);
                    continue;
                }

                // Lấy payment từ queue
                String queueItem = idempotencyService.dequeueUserPayment(userId);
                if (queueItem == null) {
                    continue;
                }

                IdempotentPaymentRequest request = parseQueueItem(queueItem);
                if (request == null) {
                    log.warn("Invalid queue item for user: {}", userId);
                    continue;
                }

                // Xử lý payment với idempotency
                processPaymentWithIdempotency(request, userId)
                        .thenAccept(response -> {
                            log.info("Payment processed from queue: {} for user: {}",
                                    response.getGatewayTransactionId(), userId);
                        })
                        .exceptionally(e -> {
                            log.error("Error processing payment from queue for user: {}", userId, e);
                        });
            }

        } catch (Exception e) {
            log.error("Error in payment queue processor", e);
        }
    }

    /**
     * Cleanup expired idempotency keys
     */
    @Scheduled(fixedDelay = 300000) // 5 phút
    public void cleanupExpiredIdempotency() {
        try {
            log.debug("Cleaning up expired idempotency keys");

            // Implementation để cleanup keys đã expired
            // Redis sẽ tự động cleanup với TTL đã set

        } catch (Exception e) {
            log.error("Error cleaning up expired idempotency", e);
        }
    }

    /**
     * Get queue statistics
     */
    public PaymentQueueStats getQueueStats(String userId) {
        return PaymentQueueStats.builder()
                .userId(userId)
                .queueSize(idempotencyService.getUserQueueSize(userId))
                .processingCount(getProcessingCount(userId))
                .build();
    }

    // Private helper methods
    private PaymentRequest convertToPaymentRequest(IdempotentPaymentRequest request) {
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

    private void validatePaymentRequest(PaymentRequest request) {
        if (request.getAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (request.getPaymentMethodId() == null || request.getPaymentMethodId().trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method is required");
        }
        // Add more validation as needed
    }

    private String createQueueItem(IdempotentPaymentRequest request) {
        return String.format("idempotency:%s|priority:%d|timestamp:%d|%s",
                request.getIdempotencyKey(),
                request.getPriority(),
                System.currentTimeMillis(),
                request.getRequestHash());
    }

    private IdempotentPaymentRequest parseQueueItem(String queueItem) {
        try {
            String[] parts = queueItem.split("\\|", 4);
            if (parts.length != 4) {
                return null;
            }

            return IdempotentPaymentRequest.builder()
                    .idempotencyKey(parts[0].substring(parts[0].indexOf(":") + 1))
                    .priority(Integer.parseInt(parts[1].substring(parts[1].indexOf(":") + 1)))
                    .build();

        } catch (Exception e) {
            log.error("Error parsing queue item: {}", queueItem, e);
            return null;
        }
    }

    private String extractUserIdFromKey(String userKey) {
        return userKey.substring("payment:queue:user:".length());
    }

    private Long getProcessingCount(String userId) {
        String processingKey = "payment:processing:" + userId;
        String count = redisTemplate.opsForValue().get(processingKey);
        return count != null ? Long.parseLong(count) : 0L;
    }

    private void publishPaymentEvent(PaymentResponse response, String eventType) {
        try {
            java.util.Map<String, Object> event = java.util.Map.of(
                    "eventType", eventType,
                    "paymentId", response.getPaymentId(),
                    "gatewayTransactionId", response.getGatewayTransactionId(),
                    "amount", response.getAmount(),
                    "currency", response.getCurrency(),
                    "status", response.getStatus(),
                    "userId", "current_user", // Would get from security context
                    "timestamp", java.time.LocalDateTime.now()
            );

            kafkaTemplate.send("payment.events", event);
        } catch (Exception e) {
            log.error("Error publishing payment event: {}", eventType, e);
        }
    }

    private void publishPaymentQueueEvent(String userId, String eventType) {
        try {
            java.util.Map<String, Object> event = java.util.Map.of(
                    "eventType", eventType,
                    "userId", userId,
                    "queueSize", idempotencyService.getUserQueueSize(userId),
                    "timestamp", java.time.LocalDateTime.now()
            );

            kafkaTemplate.send("payment.queue.events", event);
        } catch (Exception e) {
            log.error("Error publishing payment queue event: {}", eventType, e);
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaymentQueueStats {
        private String userId;
        private Long queueSize;
        private Long processingCount;
    }
}