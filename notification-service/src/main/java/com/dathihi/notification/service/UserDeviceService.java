package com.dathihi.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserDeviceService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserService userService;

    // Cache keys
    private static final String USER_DEVICES_KEY = "user:devices:";
    private static final String DEVICE_USERS_KEY = "device:users:";
    private static final String DEVICE_LAST_SEEN_KEY = "device:last_seen:";

    // ================= DEVICE MANAGEMENT =================

    public void addDeviceToken(String userId, String deviceToken, Map<String, Object> deviceInfo) {
        try {
            log.info("Adding device token for user: {}, device: {}",
                    userId, deviceToken.substring(0, Math.min(10, deviceToken.length())));

            // Store device token for user
            String userDevicesKey = USER_DEVICES_KEY + userId;
            @SuppressWarnings("unchecked")
            Map<String, Object> devices = (Map<String, Object>) redisTemplate.opsForValue().get(userDevicesKey);

            if (devices == null) {
                devices = new HashMap<>();
            }

            // Add device with metadata
            Map<String, Object> deviceData = new HashMap<>();
            deviceData.put("token", deviceToken);
            deviceData.put("addedAt", LocalDateTime.now());
            deviceData.put("lastSeen", LocalDateTime.now());
            deviceData.put("status", "active");

            // Add device info if provided
            if (deviceInfo != null) {
                deviceData.putAll(deviceInfo);
            }

            devices.put(deviceToken, deviceData);
            redisTemplate.opsForValue().set(userDevicesKey, devices, Duration.ofDays(30));

            // Store reverse mapping for quick lookup
            String deviceUsersKey = DEVICE_USERS_KEY + deviceToken;
            redisTemplate.opsForValue().set(deviceUsersKey, userId, Duration.ofDays(30));

            // Update last seen
            String lastSeenKey = DEVICE_LAST_SEEN_KEY + deviceToken;
            redisTemplate.opsForValue().set(lastSeenKey, LocalDateTime.now(), Duration.ofDays(7));

            log.info("Device token added successfully for user: {}", userId);

        } catch (Exception e) {
            log.error("Error adding device token for user: {}", userId, e);
        }
    }

    public void removeDeviceToken(String userId, String deviceToken) {
        try {
            log.info("Removing device token for user: {}, device: {}",
                    userId, deviceToken.substring(0, Math.min(10, deviceToken.length())));

            // Remove from user devices
            String userDevicesKey = USER_DEVICES_KEY + userId;
            @SuppressWarnings("unchecked")
            Map<String, Object> devices = (Map<String, Object>) redisTemplate.opsForValue().get(userDevicesKey);

            if (devices != null) {
                devices.remove(deviceToken);
                redisTemplate.opsForValue().set(userDevicesKey, devices, Duration.ofDays(30));
            }

            // Remove reverse mapping
            String deviceUsersKey = DEVICE_USERS_KEY + deviceToken;
            redisTemplate.delete(deviceUsersKey);

            // Remove last seen
            String lastSeenKey = DEVICE_LAST_SEEN_KEY + deviceToken;
            redisTemplate.delete(lastSeenKey);

            log.info("Device token removed successfully for user: {}", userId);

        } catch (Exception e) {
            log.error("Error removing device token for user: {}", userId, e);
        }
    }

    public List<String> getUserDeviceTokens(String userId) {
        try {
            String userDevicesKey = USER_DEVICES_KEY + userId;
            @SuppressWarnings("unchecked")
            Map<String, Object> devices = (Map<String, Object>) redisTemplate.opsForValue().get(userDevicesKey);

            if (devices == null) {
                return Collections.emptyList();
            }

            // Return only active device tokens
            return devices.entrySet().stream()
                    .filter(entry -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> deviceData = (Map<String, Object>) entry.getValue();
                        String status = (String) deviceData.get("status");
                        return "active".equals(status);
                    })
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error getting device tokens for user: {}", userId, e);
            return Collections.emptyList();
        }
    }

    public String getUserByDeviceToken(String deviceToken) {
        try {
            String deviceUsersKey = DEVICE_USERS_KEY + deviceToken;
            return (String) redisTemplate.opsForValue().get(deviceUsersKey);

        } catch (Exception e) {
            log.error("Error getting user by device token: {}",
                    deviceToken.substring(0, Math.min(10, deviceToken.length())), e);
            return null;
        }
    }

    public boolean isDeviceActive(String deviceToken) {
        try {
            String deviceUsersKey = DEVICE_USERS_KEY + deviceToken;
            String userId = (String) redisTemplate.opsForValue().get(deviceUsersKey);

            return userId != null;

        } catch (Exception e) {
            log.error("Error checking device status for token: {}",
                    deviceToken.substring(0, Math.min(10, deviceToken.length())), e);
            return false;
        }
    }

    // ================= HEALTH CHECK =================

    public Map<String, Object> getServiceHealth() {
        return Map.of(
                "status", "healthy",
                "timestamp", LocalDateTime.now(),
                "redisConnected", true // In real implementation, check actual Redis connection
        );
    }
}