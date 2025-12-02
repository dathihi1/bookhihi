package com.dathihi.payment.service;

import com.dathihi.payment.entity.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Publish payment event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentCreated(Payment payment) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.created",
                    "paymentId", payment.getId(),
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
            log.info("Published payment created event: paymentId={}, userId={}", payment.getId(), payment.getUserId());

        } catch (Exception e) {
            log.error("Error publishing payment created event: paymentId={}", payment.getId(), e);
        }
    }

    /**
     * Publish payment completed event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentCompleted(Payment payment, Map<String, Object> additionalData) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.completed",
                    "paymentId", payment.getId(),
                    "gatewayTransactionId", payment.getGatewayTransactionId(),
                    "userId", payment.getUserId(),
                    "amount", payment.getAmount(),
                    "currency", payment.getCurrency(),
                    "paymentType", payment.getPaymentType(),
                    "gateway", payment.getGateway(),
                    "description", payment.getDescription(),
                    "status", payment.getStatus(),
                    "processedAt", payment.getProcessedAt(),
                    "timestamp", LocalDateTime.now(),
                    "metadata", mergeMetadata(payment.getMetadata(), additionalData)
            );

            kafkaTemplate.send("payment.events", event);
            log.info("Published payment completed event: paymentId={}, userId={}, gateway={}",
                    payment.getId(), payment.getUserId(), payment.getGateway());

        } catch (Exception e) {
            log.error("Error publishing payment completed event: paymentId={}", payment.getId(), e);
        }
    }

    /**
     * Publish payment failed event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentFailed(Payment payment, String failureReason, Map<String, Object> errorData) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.failed",
                    "paymentId", payment.getId(),
                    "gatewayTransactionId", payment.getGatewayTransactionId(),
                    "userId", payment.getUserId(),
                    "amount", payment.getAmount(),
                    "currency", payment.getCurrency(),
                    "paymentType", payment.getPaymentType(),
                    "gateway", payment.getGateway(),
                    "status", payment.getStatus(),
                    "failureReason", failureReason,
                    "errorData", errorData,
                    "timestamp", LocalDateTime.now(),
                    "metadata", mergeMetadata(payment.getMetadata(), errorData)
            );

            kafkaTemplate.send("payment.events", event);
            log.info("Published payment failed event: paymentId={}, userId={}, gateway={}, reason={}",
                    payment.getId(), payment.getUserId(), payment.getGateway(), failureReason);

        } catch (Exception e) {
            log.error("Error publishing payment failed event: paymentId={}", payment.getId(), e);
        }
    }

    /**
     * Publish payment refunded event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentRefunded(Payment payment) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.refunded",
                    "paymentId", payment.getId(),
                    "gatewayTransactionId", payment.getGatewayTransactionId(),
                    "userId", payment.getUserId(),
                    "amount", payment.getAmount(),
                    "currency", payment.getCurrency(),
                    "refundAmount", payment.getRefundAmount(),
                    "refundStatus", payment.getRefundStatus(),
                    "refundedAt", payment.getRefundedAt(),
                    "timestamp", LocalDateTime.now(),
                    "metadata", payment.getMetadata()
            );

            kafkaTemplate.send("payment.events", event);
            log.info("Published payment refunded event: paymentId={}, userId={}, amount={}",
                    payment.getId(), payment.getUserId(), payment.getRefundAmount());

        } catch (Exception e) {
            log.error("Error publishing payment refunded event: paymentId={}", payment.getId(), e);
        }
    }

    /**
     * Publish payment verification event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentVerified(Payment payment) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.verified",
                    "paymentId", payment.getId(),
                    "gatewayTransactionId", payment.getGatewayTransactionId(),
                    "userId", payment.getUserId(),
                    "amount", payment.getAmount(),
                    "currency", payment.getCurrency(),
                    "status", payment.getStatus(),
                    "timestamp", LocalDateTime.now(),
                    "metadata", payment.getMetadata()
            );

            kafkaTemplate.send("payment.events", event);
            log.info("Published payment verified event: paymentId={}, userId={}", payment.getId(), payment.getUserId());

        } catch (Exception e) {
            log.error("Error publishing payment verified event: paymentId={}", payment.getId(), e);
        }
    }

    /**
     * Publish payment queue event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentEnqueued(String userId, Map<String, Object> paymentRequest) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.enqueued",
                    "userId", userId,
                    "paymentRequest", paymentRequest,
                    "queueSize", getQueueSize(userId),
                    "timestamp", LocalDateTime.now()
            );

            kafkaTemplate.send("payment.queue.events", event);
            log.info("Published payment enqueued event for user: {}", userId);

        } catch (Exception e) {
            log.error("Error publishing payment enqueued event: userId={}", userId, e);
        }
    }

    /**
     * Publish payment queue processed event
     */
    @Async("paymentEventExecutor")
    public void publishPaymentQueueProcessed(String userId, String queueItemId) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment.queue.processed",
                    "userId", userId,
                    "queueItemId", queueItemId,
                    "remainingQueueSize", getQueueSize(userId),
                    "timestamp", LocalDateTime.now()
            );

            kafkaTemplate.send("payment.queue.events", event);
            log.info("Published payment queue processed event for user: {}, item: {}", userId, queueItemId);

        } catch (Exception e) {
            log.error("Error publishing payment queue processed event: userId={}", userId, e);
        }
    }

    /**
     * Publish webhook received event
     */
    @Async("paymentEventExecutor")
    public void publishWebhookReceived(String gateway, String eventType, Map<String, Object> webhookData) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "webhook.received",
                    "gateway", gateway,
                    "webhookType", eventType,
                    "webhookData", webhookData,
                    "timestamp", LocalDateTime.now()
            );

            kafkaTemplate.send("payment.webhook.events", event);
            log.info("Published webhook received event: gateway={}, type={}", gateway, eventType);

        } catch (Exception e) {
            log.error("Error publishing webhook received event: gateway={}", gateway, e);
        }
    }

    /**
     * Publish payment method events
     */
    @Async("paymentEventExecutor")
    public void publishPaymentMethodAdded(String userId, Map<String, Object> paymentMethodData) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment_method.added",
                    "userId", userId,
                    "paymentMethodData", paymentMethodData,
                    "timestamp", LocalDateTime.now()
            );

            kafkaTemplate.send("payment.method.events", event);
            log.info("Published payment method added event for user: {}", userId);

        } catch (Exception e) {
            log.error("Error publishing payment method added event: userId={}", userId, e);
        }
    }

    @Async("paymentEventExecutor")
    public void publishPaymentMethodRemoved(String userId, Map<String, Object> paymentMethodData) {
        try {
            Map<String, Object> event = Map.of(
                    "eventType", "payment_method.removed",
                    "userId", userId,
                    "paymentMethodData", paymentMethodData,
                    "timestamp", LocalDateTime.now()
            );

            kafkaTemplate.send("payment.method.events", event);
            log.info("Published payment method removed event for user: {}", userId);

        } catch (Exception e) {
            log.error("Error publishing payment method removed event: userId={}", userId, e);
        }
    }

    /**
     * Merge metadata with additional data
     */
    private Map<String, Object> mergeMetadata(Map<String, Object> originalMetadata, Map<String, Object> additionalData) {
        if (originalMetadata == null && additionalData == null) {
            return Map.of();
        }
        if (originalMetadata == null) {
            return additionalData;
        }
        if (additionalData == null) {
            return originalMetadata;
        }

        // Combine metadata (additional data overrides original)
        return Map.of(
                "originalMetadata", originalMetadata,
                "additionalData", additionalData
        );
    }

    /**
     * Get queue size from Redis (placeholder implementation)
     */
    private Integer getQueueSize(String userId) {
        // Implementation would connect to Redis and get queue size
        return 0; // Placeholder
    }
}