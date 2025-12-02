package com.dathihi.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final RedisTemplate<String, String> redisTemplate;

    /**
     * Tạo unique key cho idempotency
     */
    public String generateIdempotencyKey(String prefix, String userId, String amount, String currency) {
        return String.format("payment:idempotency:%s:user:%s:%s:%s:%d",
                prefix,
                userId,
                amount,
                currency,
                System.currentTimeMillis());
    }

    /**
     * Tạo distributed lock key
     */
    public String generateLockKey(String resource, String identifier) {
        return String.format("payment:lock:%s:%s", resource, identifier);
    }

    /**
     * Lấy distributed lock
     */
    public boolean acquireLock(String lockKey, String lockValue, Duration timeout) {
        try {
            Boolean success = redisTemplate.opsForValue()
                    .setIfAbsent(lockKey, lockValue, timeout);

            if (Boolean.TRUE.equals(success)) {
                log.info("Acquired distributed lock: {}", lockKey);
                return true;
            }

            log.info("Failed to acquire distributed lock: {}", lockKey);
            return false;
        } catch (Exception e) {
            log.error("Error acquiring distributed lock: {}", lockKey, e);
            return false;
        }
    }

    /**
     * Release distributed lock
     */
    public void releaseLock(String lockKey, String lockValue) {
        try {
            // Chỉ release nếu lock value vẫn giữ nguyên
            String currentValue = redisTemplate.opsForValue().get(lockKey);
            if (lockValue.equals(currentValue)) {
                redisTemplate.delete(lockKey);
                log.info("Released distributed lock: {}", lockKey);
            } else {
                log.warn("Lock value mismatch, not releasing lock: {}", lockKey);
            }
        } catch (Exception e) {
            log.error("Error releasing distributed lock: {}", lockKey, e);
        }
    }

    /**
     * Kiểm tra request đã được xử lý chưa (idempotency)
     */
    public boolean isRequestProcessed(String idempotencyKey) {
        try {
            return redisTemplate.hasKey(idempotencyKey);
        } catch (Exception e) {
            log.error("Error checking idempotency: {}", idempotencyKey, e);
            return false;
        }
    }

    /**
     * Lưu response của request đã xử lý
     */
    public void saveIdempotentResponse(String idempotencyKey, String response) {
        try {
            redisTemplate.opsForValue().set(idempotencyKey, response, Duration.ofHours(24));
            log.info("Saved idempotent response for key: {}", idempotencyKey);
        } catch (Exception e) {
            log.error("Error saving idempotent response: {}", idempotencyKey, e);
        }
    }

    /**
     * Lấy response đã lưu
     */
    public String getIdempotentResponse(String idempotencyKey) {
        try {
            return redisTemplate.opsForValue().get(idempotencyKey);
        } catch (Exception e) {
            log.error("Error getting idempotent response: {}", idempotencyKey, e);
            return null;
        }
    }

    /**
     * Xóa idempotency key sau khi expired
     */
    public void expireIdempotencyKey(String idempotencyKey, Duration ttl) {
        try {
            redisTemplate.expire(idempotencyKey, ttl);
            log.info("Set expiration for idempotency key: {} TTL: {}ms", idempotencyKey, ttl.toMillis());
        } catch (Exception e) {
            log.error("Error setting idempotency expiration: {}", idempotencyKey, e);
        }
    }

    /**
     * Tạo unique lock value
     */
    public String generateLockValue() {
        return UUID.randomUUID().toString();
    }

    /**
     * Tạo key cho user payment queue
     */
    public String getUserPaymentQueueKey(String userId) {
        return String.format("payment:queue:user:%s", userId);
    }

    /**
     * Thêm request vào queue của user
     */
    public void enqueueUserPayment(String userId, String paymentRequest) {
        try {
            String queueKey = getUserPaymentQueueKey(userId);
            redisTemplate.opsForList().rightPush(queueKey, paymentRequest);
            redisTemplate.expire(queueKey, Duration.ofMinutes(30)); // Hết hạn sau 30 phút
            log.info("Enqueued payment for user: {}, queue size: {}", userId,
                    redisTemplate.opsForList().size(queueKey));
        } catch (Exception e) {
            log.error("Error enqueuing payment for user: {}", userId, e);
        }
    }

    /**
     * Lấy và xóa request đầu tiên từ queue
     */
    public String dequeueUserPayment(String userId) {
        try {
            String queueKey = getUserPaymentQueueKey(userId);
            String paymentRequest = redisTemplate.opsForList().leftPop(queueKey);

            if (paymentRequest != null) {
                log.info("Dequeued payment for user: {}", userId);
            }

            return paymentRequest;
        } catch (Exception e) {
            log.error("Error dequeuing payment for user: {}", userId, e);
            return null;
        }
    }

    /**
     * Lấy số lượng request đang chờ của user
     */
    public Long getUserQueueSize(String userId) {
        try {
            return redisTemplate.opsForList().size(getUserPaymentQueueKey(userId));
        } catch (Exception e) {
            log.error("Error getting queue size for user: {}", userId, e);
            return 0L;
        }
    }

    /**
     * Xóa queue của user
     */
    public void clearUserPaymentQueue(String userId) {
        try {
            String queueKey = getUserPaymentQueueKey(userId);
            redisTemplate.delete(queueKey);
            log.info("Cleared payment queue for user: {}", userId);
        } catch (Exception e) {
            log.error("Error clearing payment queue for user: {}", userId, e);
        }
    }
}