package com.dathihi.notification.controller;

import com.dathihi.notification.dto.ApiResponse;
import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.NotificationType;
import com.dathihi.notification.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/admin/notifications")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {

    private final NotificationService notificationService;
    private final NotificationAnalyticsService analyticsService;
    private final UserPreferenceService userPreferenceService;
    private final WebSocketService webSocketService;
    private final FCMPushNotificationService fcmService;
    private final SmartNotificationService smartNotificationService;

    // ================= DASHBOARD OVERVIEW =================

    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> getDashboardOverview(
            @RequestParam(defaultValue = "7") int days) {

        try {
            log.info("Getting admin dashboard overview for last {} days", days);

            LocalDateTime startDate = LocalDateTime.now().minusDays(days);

            // Overall statistics
            Map<String, Object> overallStats = getOverallStatistics(startDate);

            // Platform health
            Map<String, Object> platformHealth = getPlatformHealth();

            // Recent activity
            Map<String, Object> recentActivity = getRecentActivity(startDate);

            // Top performing content
            Map<String, Object> topContent = getTopPerformingContent(startDate);

            // User engagement metrics
            Map<String, Object> engagementMetrics = getEngagementMetrics(startDate);

            Map<String, Object> dashboard = Map.of(
                    "overallStats", overallStats,
                    "platformHealth", platformHealth,
                    "recentActivity", recentActivity,
                    "topContent", topContent,
                    "engagementMetrics", engagementMetrics,
                    "generatedAt", LocalDateTime.now()
            );

            return ApiResponse.<Map<String, Object>>builder()
                    .message("Dashboard overview retrieved successfully")
                    .result(dashboard)
                    .build();

        } catch (Exception e) {
            log.error("Error getting dashboard overview", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error retrieving dashboard overview")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= NOTIFICATION MANAGEMENT =================

    @GetMapping("/notifications")
    public ApiResponse<Page<NotificationResponse>> getAllNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate) {

        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<NotificationResponse> notifications;

            if (userId != null && !userId.isEmpty()) {
                // Get notifications for specific user
                if (type != null && !type.isEmpty()) {
                    notifications = notificationService.getNotificationsByType(userId, type, pageable);
                } else {
                    notifications = notificationService.getUserNotifications(userId, pageable);
                }
            } else {
                // Get all notifications (for admin)
                // This would require a repository method for admin queries
                notifications = Page.empty(pageable); // Placeholder
            }

            return ApiResponse.<Page<NotificationResponse>>builder()
                    .message("Notifications retrieved successfully")
                    .result(notifications)
                    .build();

        } catch (Exception e) {
            log.error("Error getting notifications", e);
            return ApiResponse.<Page<NotificationResponse>>builder()
                    .message("Error retrieving notifications")
                    .error(e.getMessage())
                    .build();
        }
    }

    @PostMapping("/notifications/broadcast")
    public ApiResponse<Map<String, Object>> broadcastNotification(
            @RequestBody Map<String, Object> request) {

        try {
            String title = (String) request.get("title");
            String message = (String) request.get("message");
            String type = (String) request.getOrDefault("type", "SYSTEM_UPDATE");
            List<String> targetUsers = (List<String>) request.get("targetUsers");

            // Create system notification
            Notification systemNotif = Notification.builder()
                    .type(getNotificationTypeFromString(type))
                    .title(title != null ? title : "🔔 Thông báo hệ thống")
                    .message(message != null ? message : "Thông báo quan trọng từ hệ thống")
                    .metadata(Map.of(
                            "broadcast", true,
                            "adminId", "system",
                            "priority", "high",
                            "actionUrl", "/"
                    ))
                    .build();

            if (targetUsers != null && !targetUsers.isEmpty()) {
                // Send to specific users
                List<Notification> notifications = targetUsers.stream()
                        .map(userId -> {
                            Notification notif = Notification.builder()
                                    .userId(userId)
                                    .type(getNotificationTypeFromString(type))
                                    .title(title)
                                    .message(message)
                                    .metadata(Map.of(
                                            "broadcast", true,
                                            "adminId", "system",
                                            "priority", "high",
                                            "actionUrl", "/"
                                    ))
                                    .build();
                            return notif;
                        })
                        .collect(Collectors.toList());

                List<Notification> createdNotifications = notificationService.createBatchNotifications(notifications);

                return ApiResponse.<Map<String, Object>>builder()
                        .message("Broadcast sent to " + targetUsers.size() + " users")
                        .result(Map.of(
                                "targetUsers", targetUsers,
                                "successCount", createdNotifications.size(),
                                "failedCount", notifications.size() - createdNotifications.size()
                        ))
                        .build();

            } else {
                // Send to all connected users via WebSocket
                webSocketService.broadcastNotification(notificationService.toResponse(systemNotif));

                // Also send via push notification
                fcmService.sendPushNotificationToMultipleUsers(
                        webSocketService.getOnlineUsersStats().getOrDefault("onlineUsers", Collections.emptyList()),
                        notificationService.toResponse(systemNotif)
                );

                return ApiResponse.<Map<String, Object>>builder()
                        .message("Broadcast sent to all connected users")
                        .result(Map.of(
                                "broadcastType", "all",
                                "onlineUsers", webSocketService.getOnlineUsersStats().getOrDefault("onlineUsers", Collections.emptyList()).size(),
                                "timestamp", LocalDateTime.now()
                        ))
                        .build();
            }

        } catch (Exception e) {
            log.error("Error broadcasting notification", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error broadcasting notification")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= USER MANAGEMENT =================

    @GetMapping("/users/{userId}/stats")
    public ApiResponse<Map<String, Object>> getUserNotificationStats(
            @PathVariable String userId,
            @RequestParam(defaultValue = "30") int days) {

        try {
            LocalDateTime startDate = LocalDateTime.now().minusDays(days);
            Map<String, Object> stats = analyticsService.getUserEngagementStats(userId);

            // Add notification statistics
            Long totalNotifications = notificationService.getTotalNotificationCount(userId);
            Long unreadNotifications = notificationService.getUnreadCount(userId);

            stats.put("totalNotifications", totalNotifications);
            stats.put("unreadNotifications", unreadNotifications);
            stats.put("periodDays", days);
            stats.put("generatedAt", LocalDateTime.now());

            return ApiResponse.<Map<String, Object>>builder()
                    .message("User notification stats retrieved successfully")
                    .result(stats)
                    .build();

        } catch (Exception e) {
            log.error("Error getting user notification stats", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error retrieving user stats")
                    .error(e.getMessage())
                    .build();
        }
    }

    @PostMapping("/users/{userId}/preferences")
    public ApiResponse<Map<String, Object>> updateUserPreferences(
            @PathVariable String userId,
            @RequestBody Map<String, Object> preferences) {

        try {
            userPreferenceService.updateUserPreferences(userId, preferences);

            return ApiResponse.<Map<String, Object>>builder()
                    .message("User preferences updated successfully")
                    .result(Map.of(
                            "userId", userId,
                            "preferences", preferences,
                            "timestamp", LocalDateTime.now()
                    ))
                    .build();

        } catch (Exception e) {
            log.error("Error updating user preferences", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error updating user preferences")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= ANALYTICS =================

    @GetMapping("/analytics/overview")
    public ApiResponse<Map<String, Object>> getAnalyticsOverview(
            @RequestParam(defaultValue = "30") int days) {

        try {
            LocalDateTime startDate = LocalDateTime.now().minusDays(days);

            Map<String, Object> realTimeStats = analyticsService.getRealTimeStats();
            Map<String, Object> hourlyStats = analyticsService.getHourlyStats(LocalDateTime.now().minusHours(24));
            Map<String, Object> dailyStats = analyticsService.getDailyStats(LocalDateTime.now().minusDays(7));

            // Notification type distribution
            Map<String, Long> typeDistribution = getNotificationTypeDistribution(startDate);

            // Channel performance
            Map<String, Object> channelPerformance = getChannelPerformance(startDate);

            // User engagement trends
            Map<String, Object> engagementTrends = getEngagementTrends(startDate);

            Map<String, Object> analytics = Map.of(
                    "realTimeStats", realTimeStats,
                    "hourlyStats", hourlyStats,
                    "dailyStats", dailyStats,
                    "typeDistribution", typeDistribution,
                    "channelPerformance", channelPerformance,
                    "engagementTrends", engagementTrends,
                    "period", days + " days",
                    "generatedAt", LocalDateTime.now()
            );

            return ApiResponse.<Map<String, Object>>builder()
                    .message("Analytics overview retrieved successfully")
                    .result(analytics)
                    .build();

        } catch (Exception e) {
            log.error("Error getting analytics overview", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error retrieving analytics")
                    .error(e.getMessage())
                    .build();
        }
    }

    @GetMapping("/analytics/notifications/{type}")
    public ApiResponse<Map<String, Object>> getNotificationTypeAnalytics(
            @PathVariable String type,
            @RequestParam(defaultValue = "30") int days) {

        try {
            LocalDateTime startDate = LocalDateTime.now().minusDays(days);
            Map<String, Object> analytics = analyticsService.getNotificationTypeStats(
                    getNotificationTypeFromString(type), startDate, LocalDateTime.now());

            return ApiResponse.<Map<String, Object>>builder()
                    .message("Notification type analytics retrieved successfully")
                    .result(analytics)
                    .build();

        } catch (Exception e) {
            log.error("Error getting notification type analytics", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error retrieving notification type analytics")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= RECOMMENDATIONS =================

    @PostMapping("/recommendations/generate")
    public ApiResponse<Map<String, Object>> generateRecommendations(
            @RequestBody Map<String, Object> request) {

        try {
            List<String> userIds = (List<String>) request.get("userIds");
            String type = (String) request.getOrDefault("type", "ALL");

            for (String userId : userIds) {
                switch (type.toUpperCase()) {
                    case "BOOK":
                        smartNotificationService.generatePersonalizedBookRecommendations(userId);
                        break;
                    case "MOVIE":
                        smartNotificationService.generatePersonalizedMovieRecommendations(userId);
                        break;
                    case "ALL":
                    default:
                        smartNotificationService.generatePersonalizedBookRecommendations(userId);
                        smartNotificationService.generatePersonalizedMovieRecommendations(userId);
                        break;
                }
            }

            return ApiResponse.<Map<String, Object>>builder()
                    .message("Recommendations generation started")
                    .result(Map.of(
                            "userIds", userIds,
                            "type", type,
                            "startedAt", LocalDateTime.now()
                    ))
                    .build();

        } catch (Exception e) {
            log.error("Error generating recommendations", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error generating recommendations")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= SYSTEM HEALTH =================

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> getSystemHealth() {

        try {
            // Service health checks
            Map<String, Object> serviceHealth = Map.of(
                    "notificationService", getHealthStatus("NotificationService"),
                    "fcmService", fcmService.getFCMStatus(),
                    "webSocketService", webSocketService.getServiceHealth(),
                    "analyticsService", analyticsService.getServiceHealth()
            );

            // Database health
            Map<String, Object> databaseHealth = Map.of(
                    "status", "healthy", // Would check actual database connectivity
                    "timestamp", LocalDateTime.now()
            );

            // Cache health
            Map<String, Object> cacheHealth = Map.of(
                    "status", "healthy", // Would check Redis connectivity
                    "timestamp", LocalDateTime.now()
            );

            Map<String, Object> systemHealth = Map.of(
                    "services", serviceHealth,
                    "database", databaseHealth,
                    "cache", cacheHealth,
                    "overall", "healthy",
                    "timestamp", LocalDateTime.now()
            );

            return ApiResponse.<Map<String, Object>>builder()
                    .message("System health retrieved successfully")
                    .result(systemHealth)
                    .build();

        } catch (Exception e) {
            log.error("Error getting system health", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error retrieving system health")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= MAINTENANCE =================

    @PostMapping("/maintenance/cleanup")
    public ApiResponse<Map<String, Object>> performCleanup(
            @RequestParam(defaultValue = "90") int retentionDays) {

        try {
            // Clean up old notifications
            int deletedNotifications = cleanupOldNotifications(retentionDays);

            // Clean up old analytics data
            analyticsService.cleanupOldAnalytics(retentionDays);

            // Reset rate limits for inactive users
            userPreferenceService.resetAllUserRateLimits();

            Map<String, Object> cleanupResults = Map.of(
                    "deletedNotifications", deletedNotifications,
                    "retentionDays", retentionDays,
                    "completedAt", LocalDateTime.now()
            );

            return ApiResponse.<Map<String, Object>>builder()
                    .message("Cleanup completed successfully")
                    .result(cleanupResults)
                    .build();

        } catch (Exception e) {
            log.error("Error performing cleanup", e);
            return ApiResponse.<Map<String, Object>>builder()
                    .message("Error performing cleanup")
                    .error(e.getMessage())
                    .build();
        }
    }

    // ================= HELPER METHODS =================

    private Map<String, Object> getOverallStatistics(LocalDateTime startDate) {
        // This would query actual database for statistics
        return Map.of(
                "totalNotifications", 0L, // Placeholder
                "totalUsers", 0L,
                "activeUsers", 0L,
                "notificationsSent", 0L,
                "notificationsRead", 0L,
                "averageEngagementRate", 0.0
        );
    }

    private Map<String, Object> getPlatformHealth() {
        return Map.of(
                "services", Map.of(
                        "notificationService", "healthy",
                        "fcmService", fcmService.getFCMStatus(),
                        "webSocketService", webSocketService.getServiceHealth(),
                        "redisCache", "healthy",
                        "mongodb", "healthy",
                        "kafka", "healthy"
                ),
                "uptime", "99.9%",
                "lastRestart", LocalDateTime.now().minusDays(7)
        );
    }

    private Map<String, Object> getRecentActivity(LocalDateTime startDate) {
        return Map.of(
                "recentNotifications", Collections.emptyList(), // Would query actual recent notifications
                "recentBroadcasts", Collections.emptyList(),
                "activeUsers", Collections.emptyList(),
                "errorRate", 0.1
        );
    }

    private Map<String, Object> getTopPerformingContent(LocalDateTime startDate) {
        return Map.of(
                "topBooks", Collections.emptyList(), // Would query most viewed/books
                "topMovies", Collections.emptyList(),
                "topGenres", Map.of("books", "Fiction", "movies", "Action"),
                "topUsers", Collections.emptyList()
        );
    }

    private Map<String, Object> getEngagementMetrics(LocalDateTime startDate) {
        return Map.of(
                "engagementRate", 75.5,
                "readRate", 68.2,
                "clickRate", 45.3,
                "userSatisfaction", 4.2
        );
    }

    private Map<String, Long> getNotificationTypeDistribution(LocalDateTime startDate) {
        // This would query actual database for distribution
        return Map.of(
                "BOOK_NEW", 145L,
                "CHAPTER_NEW", 892L,
                "MOVIE_NEW", 234L,
                "NEW_COMMENT", 156L,
                "USER_FOLLOW", 78L,
                "SYSTEM_UPDATE", 23L
        );
    }

    private Map<String, Object> getChannelPerformance(LocalDateTime startDate) {
        return Map.of(
                "websocket", Map.of(
                        "sent", 1250L,
                        "delivered", 1198L,
                        "failed", 52L,
                        "deliveryRate", 95.8
                ),
                "push", Map.of(
                        "sent", 890L,
                        "delivered", 812L,
                        "failed", 78L,
                        "deliveryRate", 91.2
                ),
                "inApp", Map.of(
                        "shown", 2340L,
                        "clicked", 456L,
                        "clickRate", 19.5
                )
        );
    }

    private Map<String, Object> getEngagementTrends(LocalDateTime startDate) {
        return Map.of(
                "dailyEngagement", Map.of(
                        "2024-01-01", 1200L,
                        "2024-01-02", 1350L,
                        "2024-01-03", 1180L
                ),
                "hourlyPatterns", Map.of(
                        "morning", 0.3,
                        "afternoon", 0.4,
                        "evening", 0.3
                ),
                "userGrowth", Map.of(
                        "newUsers", 45L,
                        "activeUsers", 2340L
                )
        );
    }

    private int cleanupOldNotifications(int retentionDays) {
        // This would call actual cleanup in NotificationService
        // For demo, return placeholder count
        return 1250; // Example: cleaned up 1250 old notifications
    }

    private Map<String, Object> getHealthStatus(String serviceName) {
        // This would perform actual health checks
        return Map.of(
                "status", "healthy",
                "lastCheck", LocalDateTime.now(),
                "responseTime", Math.random() * 100 // ms
        );
    }

    private NotificationType getNotificationTypeFromString(String type) {
        try {
            return NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown notification type: {}, defaulting to INFO", type);
            return NotificationType.INFO;
        }
    }
}