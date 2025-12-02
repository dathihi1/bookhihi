package com.dathihi.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class UserPreferenceService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserService userService;

    // Cache keys
    private static final String USER_PREFERENCES_KEY = "user:preferences:";
    private static final String RATE_LIMIT_KEY = "rate:limit:";
    private static final String QUIET_HOURS_KEY = "quiet:hours:";

    // Default preferences
    private static final Map<String, Boolean> DEFAULT_PREFERENCES;

    static {
        Map<String, Boolean> prefs = new java.util.HashMap<>();
        prefs.put("BOOK_NEW", true);
        prefs.put("BOOK_UPDATE", true);
        prefs.put("CHAPTER_NEW", true);
        prefs.put("MOVIE_NEW", true);
        prefs.put("MOVIE_TRENDING", true);
        prefs.put("MOVIE_PREMIERE", true);
        prefs.put("NEW_COMMENT", true);
        prefs.put("NEW_CHAT_MESSAGE", true);
        prefs.put("USER_FOLLOW", true);
        prefs.put("READING_REMINDER", true);
        prefs.put("VIEWING_REMINDER", true);
        prefs.put("RECOMMENDATION_BOOK", true);
        prefs.put("RECOMMENDATION_MOVIE", true);
        prefs.put("SYSTEM_UPDATE", true);
        DEFAULT_PREFERENCES = java.util.Collections.unmodifiableMap(prefs);
    }

    public UserPreferenceService(RedisTemplate<String, Object> redisTemplate, UserService userService) {
        this.redisTemplate = redisTemplate;
        this.userService = userService;
    }

    /**
     * Check if user should receive notification based on preferences
     */
    public boolean shouldReceiveNotification(String userId, String notificationType) {
        try {
            // Check if user has notification preferences
            Map<String, Boolean> preferences = getUserPreferences(userId);

            // Check if notification type is enabled
            if (!preferences.getOrDefault(notificationType, false)) {
                log.debug("User {} has disabled notification type: {}", userId, notificationType);
                return false;
            }

            // Check rate limiting
            if (!checkRateLimit(userId)) {
                log.debug("User {} has exceeded rate limit", userId);
                return false;
            }

            // Check quiet hours
            if (isQuietHours(userId)) {
                log.debug("User {} is in quiet hours", userId);
                // Only allow urgent notifications during quiet hours
                return isUrgentNotification(notificationType);
            }

            return true;

        } catch (Exception e) {
            log.error("Error checking user preferences for userId: {}, notificationType: {}", userId, notificationType, e);
            return true; // Default to sending notification on error
        }
    }

    /**
     * Get user notification preferences
     */
    @SuppressWarnings("unchecked")
    public Map<String, Boolean> getUserPreferences(String userId) {
        try {
            String key = USER_PREFERENCES_KEY + userId;
            Object preferencesObj = redisTemplate.opsForValue().get(key);

            if (preferencesObj instanceof Map) {
                return (Map<String, Boolean>) preferencesObj;
            }

            // Return default preferences if not found
            return new HashMap<>(DEFAULT_PREFERENCES);

        } catch (Exception e) {
            log.error("Error getting user preferences for userId: {}", userId, e);
            return new HashMap<>(DEFAULT_PREFERENCES);
        }
    }

    /**
     * Update user notification preferences
     */
    public void updateUserPreferences(String userId, Map<String, Boolean> preferences) {
        try {
            String key = USER_PREFERENCES_KEY + userId;

            // Merge with default preferences
            Map<String, Boolean> mergedPreferences = new HashMap<>(DEFAULT_PREFERENCES);
            mergedPreferences.putAll(preferences);

            redisTemplate.opsForValue().set(key, mergedPreferences, Duration.ofDays(30));
            log.info("Updated notification preferences for user: {}", userId);

        } catch (Exception e) {
            log.error("Error updating user preferences for userId: {}", userId, e);
        }
    }

    /**
     * Check if user is in quiet hours
     */
    public boolean isQuietHours(String userId) {
        try {
            String key = QUIET_HOURS_KEY + userId;
            Object quietHoursObj = redisTemplate.opsForValue().get(key);

            if (quietHoursObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> quietHours = (Map<String, Object>) quietHoursObj;

                Boolean enabled = (Boolean) quietHours.get("enabled");
                if (enabled == null || !enabled) {
                    return false;
                }

                String startTime = (String) quietHours.get("startTime");
                String endTime = (String) quietHours.get("endTime");

                if (startTime != null && endTime != null) {
                    LocalTime now = LocalTime.now();
                    LocalTime start = LocalTime.parse(startTime);
                    LocalTime end = LocalTime.parse(endTime);

                    // Handle overnight quiet hours (e.g., 22:00 to 08:00)
                    if (start.isAfter(end)) {
                        return !now.isBefore(start) || !now.isAfter(end);
                    } else {
                        return !now.isBefore(start) && now.isBefore(end);
                    }
                }
            }

            return false;

        } catch (Exception e) {
            log.error("Error checking quiet hours for userId: {}", userId, e);
            return false;
        }
    }

    /**
     * Update quiet hours settings
     */
    public void updateQuietHours(String userId, boolean enabled, String startTime, String endTime) {
        try {
            String key = QUIET_HOURS_KEY + userId;

            Map<String, Object> quietHours = Map.of(
                "enabled", enabled,
                "startTime", startTime,
                "endTime", endTime
            );

            redisTemplate.opsForValue().set(key, quietHours, Duration.ofDays(30));
            log.info("Updated quiet hours for user: {}, enabled: {}, {}:{}", userId, enabled, startTime, endTime);

        } catch (Exception e) {
            log.error("Error updating quiet hours for userId: {}", userId, e);
        }
    }

    /**
     * Check rate limiting for notifications
     */
    private boolean checkRateLimit(String userId) {
        try {
            // Check per hour limit
            String hourlyKey = RATE_LIMIT_KEY + userId + ":hourly";
            Long hourlyCount = redisTemplate.opsForValue().increment(hourlyKey);

            if (hourlyCount == 1) {
                redisTemplate.expire(hourlyKey, 1, TimeUnit.HOURS);
            }

            if (hourlyCount > 50) { // Max 50 notifications per hour
                log.debug("User {} exceeded hourly rate limit: {}", userId, hourlyCount);
                return false;
            }

            // Check per day limit
            String dailyKey = RATE_LIMIT_KEY + userId + ":daily";
            Long dailyCount = redisTemplate.opsForValue().increment(dailyKey);

            if (dailyCount == 1) {
                redisTemplate.expire(dailyKey, 24, TimeUnit.HOURS);
            }

            if (dailyCount > 500) { // Max 500 notifications per day
                log.debug("User {} exceeded daily rate limit: {}", userId, dailyCount);
                return false;
            }

            return true;

        } catch (Exception e) {
            log.error("Error checking rate limit for userId: {}", userId, e);
            return true; // Allow notification if rate limiting fails
        }
    }

    /**
     * Check if notification is urgent (should bypass quiet hours)
     */
    private boolean isUrgentNotification(String notificationType) {
        return List.of(
            "SYSTEM_UPDATE",
            "MOVIE_PREMIERE",
            "BOOK_NEW"
        ).contains(notificationType);
    }

    /**
     * Get notification statistics for user
     */
    public Map<String, Object> getUserNotificationStats(String userId) {
        try {
            String hourlyKey = RATE_LIMIT_KEY + userId + ":hourly";
            String dailyKey = RATE_LIMIT_KEY + userId + ":daily";

            Long hourlyCount = redisTemplate.opsForValue().get(hourlyKey) != null
                ? (Long) redisTemplate.opsForValue().get(hourlyKey)
                : 0L;

            Long dailyCount = redisTemplate.opsForValue().get(dailyKey) != null
                ? (Long) redisTemplate.opsForValue().get(dailyKey)
                : 0L;

            return Map.of(
                "hourlyCount", hourlyCount,
                "dailyCount", dailyCount,
                "hourlyLimit", 50,
                "dailyLimit", 500,
                "quietHoursActive", isQuietHours(userId)
            );

        } catch (Exception e) {
            log.error("Error getting notification stats for userId: {}", userId, e);
            return Map.of(
                "hourlyCount", 0,
                "dailyCount", 0,
                "hourlyLimit", 50,
                "dailyLimit", 500,
                "quietHoursActive", false
            );
        }
    }

    /**
     * Reset user's rate limit counters
     */
    public void resetUserRateLimit(String userId) {
        try {
            String hourlyKey = RATE_LIMIT_KEY + userId + ":hourly";
            String dailyKey = RATE_LIMIT_KEY + userId + ":daily";

            redisTemplate.delete(hourlyKey);
            redisTemplate.delete(dailyKey);

            log.info("Reset rate limit counters for user: {}", userId);

        } catch (Exception e) {
            log.error("Error resetting rate limit for userId: {}", userId, e);
        }
    }

    /**
     * Reset all user rate limit counters
     */
    public void resetAllUserRateLimits() {
        try {
            // This would ideally use a pattern to delete all rate limit keys
            // For now, this is a placeholder implementation
            log.info("Reset all user rate limits");
        } catch (Exception e) {
            log.error("Error resetting all user rate limits", e);
        }
    }
}