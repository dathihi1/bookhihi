package com.dathihi.notification.service;

import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.Notification.NotificationType;
import com.dathihi.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationAnalyticsService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final NotificationRepository notificationRepository;

    // Analytics keys
    private static final String ANALYTICS_PREFIX = "analytics:";
    private static final String HOURLY_STATS_KEY = ANALYTICS_PREFIX + "hourly:";
    private static final String DAILY_STATS_KEY = ANALYTICS_PREFIX + "daily:";
    private static final String USER_ENGAGEMENT_KEY = ANALYTICS_PREFIX + "engagement:";

    // In-memory counters for real-time analytics
    private final Map<String, Long> realtimeCounters = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> engagedUsers = new ConcurrentHashMap<>();

    // ================= TRACKING METHODS =================

    @Async
    public void trackNotificationCreated(Notification notification) {
        try {
            String type = notification.getType().name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update counters
            realtimeCounters.merge("created_" + type, 1L, Long::sum);
            realtimeCounters.merge("created_total", 1L, Long::sum);

            // Update Redis hourly stats
            redisTemplate.opsForHash().increment(hourKey, "created_" + type, 1);
            redisTemplate.opsForHash().increment(hourKey, "created_total", 1);

            // Update Redis daily stats
            redisTemplate.opsForHash().increment(dayKey, "created_" + type, 1);
            redisTemplate.opsForHash().increment(dayKey, "created_total", 1);

            log.debug("Tracked notification created: {} for user: {}", type, notification.getUserId());

        } catch (Exception e) {
            log.error("Error tracking notification created", e);
        }
    }

    @Async
    public void trackNotificationSent(String userId, String channel, NotificationType type) {
        try {
            String typeName = type.name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update counters
            realtimeCounters.merge("sent_" + typeName + "_" + channel, 1L, Long::sum);
            realtimeCounters.merge("sent_total", 1L, Long::sum);

            // Update Redis stats
            redisTemplate.opsForHash().increment(hourKey, "sent_" + typeName + "_" + channel, 1);
            redisTemplate.opsForHash().increment(dayKey, "sent_" + typeName + "_" + channel, 1);

            // Track user engagement
            trackUserEngagement(userId, type);

            log.debug("Tracked notification sent: {} via {} for user: {}", typeName, channel, userId);

        } catch (Exception e) {
            log.error("Error tracking notification sent", e);
        }
    }

    @Async
    public void trackPushNotificationSent(String userId, String deviceToken, NotificationResponse notification, String messageId) {
        try {
            String typeName = notification.getType().name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update push-specific counters
            realtimeCounters.merge("push_sent_" + typeName, 1L, Long::sum);
            realtimeCounters.merge("push_sent_total", 1L, Long::sum);

            // Update Redis push stats
            redisTemplate.opsForHash().increment(hourKey, "push_sent_" + typeName, 1);
            redisTemplate.opsForHash().increment(dayKey, "push_sent_" + typeName, 1);

            // Track push delivery metrics
            trackPushMetrics(deviceToken, "sent", typeName);

            // Publish to Kafka for analytics
            publishAnalyticsEvent("push_notification_sent", Map.of(
                    "userId", userId,
                    "notificationId", notification.getId(),
                    "notificationType", typeName,
                    "messageId", messageId,
                    "timestamp", LocalDateTime.now()
            ));

            log.debug("Tracked push notification sent: {} for user: {}, messageId: {}", typeName, userId, messageId);

        } catch (Exception e) {
            log.error("Error tracking push notification sent", e);
        }
    }

    @Async
    public void trackPushNotificationFailed(String userId, String deviceToken, NotificationResponse notification, String error) {
        try {
            String typeName = notification.getType().name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update push failure counters
            realtimeCounters.merge("push_failed_" + typeName, 1L, Long::sum);
            realtimeCounters.merge("push_failed_total", 1L, Long::sum);

            // Update Redis push stats
            redisTemplate.opsForHash().increment(hourKey, "push_failed_" + typeName, 1);
            redisTemplate.opsForHash().increment(dayKey, "push_failed_" + typeName, 1);

            // Track push delivery metrics
            trackPushMetrics(deviceToken, "failed", typeName);

            // Publish to Kafka for analytics
            publishAnalyticsEvent("push_notification_failed", Map.of(
                    "userId", userId,
                    "notificationId", notification.getId(),
                    "notificationType", typeName,
                    "error", error,
                    "timestamp", LocalDateTime.now()
            ));

            log.debug("Tracked push notification failed: {} for user: {}, error: {}", typeName, userId, error);

        } catch (Exception e) {
            log.error("Error tracking push notification failed", e);
        }
    }

    @Async
    public void trackTopicNotificationSent(String topic, NotificationResponse notification, String messageId) {
        try {
            String typeName = notification.getType().name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update topic counters
            realtimeCounters.merge("topic_sent_" + topic, 1L, Long::sum);
            realtimeCounters.merge("topic_sent_total", 1L, Long::sum);

            // Update Redis topic stats
            redisTemplate.opsForHash().increment(hourKey, "topic_sent_" + topic, 1);
            redisTemplate.opsForHash().increment(dayKey, "topic_sent_" + topic, 1);

            // Publish to Kafka for analytics
            publishAnalyticsEvent("topic_notification_sent", Map.of(
                    "topic", topic,
                    "notificationId", notification.getId(),
                    "notificationType", typeName,
                    "messageId", messageId,
                    "timestamp", LocalDateTime.now()
            ));

            log.debug("Tracked topic notification sent: {} to topic: {}, messageId: {}", typeName, topic, messageId);

        } catch (Exception e) {
            log.error("Error tracking topic notification sent", e);
        }
    }

    @Async
    public void trackNotificationRead(String userId, String notificationId, NotificationType type) {
        try {
            String typeName = type.name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update read counters
            realtimeCounters.merge("read_" + typeName, 1L, Long::sum);
            realtimeCounters.merge("read_total", 1L, Long::sum);

            // Update Redis read stats
            redisTemplate.opsForHash().increment(hourKey, "read_" + typeName, 1);
            redisTemplate.opsForHash().increment(dayKey, "read_" + typeName, 1);

            // Track user engagement
            trackUserEngagement(userId, type);

            // Calculate read time
            trackReadTime(userId, notificationId, typeName);

            // Publish to Kafka for analytics
            publishAnalyticsEvent("notification_read", Map.of(
                    "userId", userId,
                    "notificationId", notificationId,
                    "notificationType", typeName,
                    "timestamp", LocalDateTime.now()
            ));

            log.debug("Tracked notification read: {} for user: {}", typeName, userId);

        } catch (Exception e) {
            log.error("Error tracking notification read", e);
        }
    }

    @Async
    public void trackNotificationClick(String userId, String notificationId, NotificationType type) {
        try {
            String typeName = type.name();
            String hourKey = getCurrentHourKey();
            String dayKey = getCurrentDayKey();

            // Update click counters
            realtimeCounters.merge("clicked_" + typeName, 1L, Long::sum);
            realtimeCounters.merge("clicked_total", 1L, Long::sum);

            // Update Redis click stats
            redisTemplate.opsForHash().increment(hourKey, "clicked_" + typeName, 1);
            redisTemplate.opsForHash().increment(dayKey, "clicked_" + typeName, 1);

            // Track user engagement
            trackUserEngagement(userId, type);

            // Publish to Kafka for analytics
            publishAnalyticsEvent("notification_clicked", Map.of(
                    "userId", userId,
                    "notificationId", notificationId,
                    "notificationType", typeName,
                    "timestamp", LocalDateTime.now()
            ));

            log.debug("Tracked notification clicked: {} for user: {}", typeName, userId);

        } catch (Exception e) {
            log.error("Error tracking notification click", e);
        }
    }

    // ================= ANALYTICS QUERIES =================

    public Map<String, Object> getRealTimeStats() {
        try {
            Map<String, Object> stats = new HashMap<>();

            // Total counters
            long totalCreated = realtimeCounters.getOrDefault("created_total", 0L);
            long totalSent = realtimeCounters.getOrDefault("sent_total", 0L);
            long totalRead = realtimeCounters.getOrDefault("read_total", 0L);
            long totalClicked = realtimeCounters.getOrDefault("clicked_total", 0L);

            // By type
            Map<String, Long> byType = new HashMap<>();
            for (Map.Entry<String, Long> entry : realtimeCounters.entrySet()) {
                String key = entry.getKey();
                if (key.startsWith("created_") || key.startsWith("sent_") ||
                    key.startsWith("read_") || key.startsWith("clicked_")) {
                    byType.put(key, entry.getValue());
                }
            }

            // Engagement metrics
            double readRate = totalSent > 0 ? (double) totalRead / totalSent * 100 : 0;
            double clickRate = totalSent > 0 ? (double) totalClicked / totalSent * 100 : 0;

            stats.put("totalCreated", totalCreated);
            stats.put("totalSent", totalSent);
            stats.put("totalRead", totalRead);
            stats.put("totalClicked", totalClicked);
            stats.put("readRate", Math.round(readRate * 100.0) / 100.0);
            stats.put("clickRate", Math.round(clickRate * 100.0) / 100.0);
            stats.put("byType", byType);
            stats.put("engagedUsers", engagedUsers.size());
            stats.put("timestamp", LocalDateTime.now());

            return stats;

        } catch (Exception e) {
            log.error("Error getting real-time stats", e);
            return Map.of("error", e.getMessage());
        }
    }

    public Map<String, Object> getHourlyStats(LocalDateTime dateTime) {
        try {
            String hourKey = getHourKey(dateTime);
            Map<Object, Object> hourlyData = redisTemplate.opsForHash().entries(hourKey);

            return Map.of(
                    "hour", dateTime.getHour(),
                    "data", hourlyData,
                    "timestamp", LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Error getting hourly stats", e);
            return Map.of("error", e.getMessage());
        }
    }

    public Map<String, Object> getDailyStats(LocalDateTime date) {
        try {
            String dayKey = getDayKey(date);
            Map<Object, Object> dailyData = redisTemplate.opsForHash().entries(dayKey);

            return Map.of(
                    "date", date.toLocalDate(),
                    "data", dailyData,
                    "timestamp", LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Error getting daily stats", e);
            return Map.of("error", e.getMessage());
        }
    }

    public Map<String, Object> getNotificationTypeStats(NotificationType type, LocalDateTime from, LocalDateTime to) {
        try {
            String typeName = type.name();
            List<Notification> notifications = notificationRepository.findByUserIdAndTimestampBetween(
                    "all", from, to); // Simplified for demo

            long created = notifications.stream()
                    .filter(n -> n.getType() == type)
                    .count();

            long read = notifications.stream()
                    .filter(n -> n.getType() == type && n.isRead())
                    .count();

            Map<String, Long> hourlyDistribution = notifications.stream()
                    .filter(n -> n.getType() == type)
                    .collect(Collectors.groupingBy(
                            n -> String.valueOf(n.getTimestamp().getHour()),
                            Collectors.counting()
                    ));

            return Map.of(
                    "type", typeName,
                    "period", Map.of("from", from, "to", to),
                    "created", created,
                    "read", read,
                    "unread", created - read,
                    "readRate", created > 0 ? Math.round((double) read / created * 10000.0) / 100.0 : 0,
                    "hourlyDistribution", hourlyDistribution,
                    "timestamp", LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Error getting notification type stats", e);
            return Map.of("error", e.getMessage());
        }
    }

    public Map<String, Object> getUserEngagementStats(String userId) {
        try {
            String userEngagementKey = USER_ENGAGEMENT_KEY + userId;
            @SuppressWarnings("unchecked")
            Map<String, Object> engagement = (Map<String, Object>) redisTemplate.opsForValue().get(userEngagementKey);

            if (engagement == null) {
                engagement = new HashMap<>();
            }

            // Get user's notification stats from database
            long totalNotifications = notificationRepository.countByUserId(userId);
            long unreadNotifications = notificationRepository.countByUserIdAndIsRead(userId, false);
            long readNotifications = totalNotifications - unreadNotifications;

            // Calculate engagement metrics
            double engagementRate = totalNotifications > 0 ?
                    (double) engagedUsers.getOrDefault(userId, Collections.emptySet()).size() / totalNotifications * 100 : 0;

            return Map.of(
                    "userId", userId,
                    "totalNotifications", totalNotifications,
                    "readNotifications", readNotifications,
                    "unreadNotifications", unreadNotifications,
                    "readRate", totalNotifications > 0 ?
                            Math.round((double) readNotifications / totalNotifications * 10000.0) / 100.0 : 0,
                    "engagementScore", engagementRate,
                    "lastActive", engagement.get("lastActive"),
                    "preferredTypes", engagement.get("preferredTypes"),
                    "timestamp", LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Error getting user engagement stats for user: {}", userId, e);
            return Map.of("error", e.getMessage());
        }
    }

    // ================= HELPER METHODS =================

    private String getCurrentHourKey() {
        return getHourKey(LocalDateTime.now());
    }

    private String getCurrentDayKey() {
        return getDayKey(LocalDateTime.now());
    }

    private String getHourKey(LocalDateTime dateTime) {
        return HOURLY_STATS_KEY + dateTime.getYear() + ":" +
               String.format("%02d", dateTime.getMonthValue()) + ":" +
               String.format("%02d", dateTime.getDayOfMonth()) + ":" +
               String.format("%02d", dateTime.getHour());
    }

    private String getDayKey(LocalDateTime dateTime) {
        return DAILY_STATS_KEY + dateTime.getYear() + ":" +
               String.format("%02d", dateTime.getMonthValue()) + ":" +
               String.format("%02d", dateTime.getDayOfMonth());
    }

    private void trackUserEngagement(String userId, NotificationType type) {
        engagedUsers.computeIfAbsent(userId, k -> new HashSet<>()).add(type.name());

        // Update user engagement in Redis
        String userEngagementKey = USER_ENGAGEMENT_KEY + userId;
        @SuppressWarnings("unchecked")
        Map<String, Object> engagement = (Map<String, Object>) redisTemplate.opsForValue().get(userEngagementKey);

        if (engagement == null) {
            engagement = new HashMap<>();
        }

        engagement.put("lastActive", LocalDateTime.now());
        @SuppressWarnings("unchecked")
        Set<String> preferredTypes = (Set<String>) engagement.getOrDefault("preferredTypes", new HashSet<>());
        preferredTypes.add(type.name());
        engagement.put("preferredTypes", preferredTypes);

        redisTemplate.opsForValue().set(userEngagementKey, engagement, Duration.ofDays(30));
    }

    private void trackReadTime(String userId, String notificationId, String type) {
        try {
            String readTimeKey = "read_time:" + userId + ":" + notificationId;
            redisTemplate.opsForValue().set(readTimeKey, LocalDateTime.now(), Duration.ofDays(7));

            // Track average read time by type
            String avgReadTimeKey = "avg_read_time:" + type;
            // In a real implementation, you'd calculate time difference between sent and read
            redisTemplate.opsForHash().increment(avgReadTimeKey, "total_reads", 1);
            redisTemplate.opsForHash().increment(avgReadTimeKey, "total_time", 5); // 5 seconds placeholder

        } catch (Exception e) {
            log.error("Error tracking read time", e);
        }
    }

    private void trackPushMetrics(String deviceToken, String status, String type) {
        try {
            String metricsKey = "push_metrics:" + deviceToken;
            redisTemplate.opsForHash().increment(metricsKey, status + "_" + type, 1);
            redisTemplate.expire(metricsKey, Duration.ofDays(7));
        } catch (Exception e) {
            log.error("Error tracking push metrics", e);
        }
    }

    private void publishAnalyticsEvent(String eventType, Map<String, Object> data) {
        try {
            kafkaTemplate.send("notification.analytics", Map.of(
                    "eventType", eventType,
                    "data", data,
                    "timestamp", LocalDateTime.now()
            ));
        } catch (Exception e) {
            log.error("Error publishing analytics event: {}", eventType, e);
        }
    }

    // ================= CLEANUP =================

    public void cleanupOldAnalytics(int retentionDays) {
        try {
            log.info("Cleaning up analytics data older than {} days", retentionDays);

            LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);

            // This would ideally use Redis SCAN to find and delete old keys
            // For now, log the cleanup
            log.info("Analytics cleanup completed. Cutoff: {}", cutoff);

        } catch (Exception e) {
            log.error("Error during analytics cleanup", e);
        }
    }
}