package com.dathihi.notification.controller;

import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.service.NotificationService;
import com.dathihi.notification.service.UserPreferenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class WebSocketController {

    private final NotificationService notificationService;
    private final UserPreferenceService userPreferenceService;
    private final SimpMessageSendingOperations messagingTemplate;

    // ================= SUBSCRIPTION MAPPINGS =================

    @SubscribeMapping("/user/{userId}/notifications")
    public List<NotificationResponse> subscribeToNotifications(
            @DestinationVariable String userId,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} subscribed to notifications", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized subscription attempt: {} trying to subscribe to {}", currentUserId, userId);
            return List.of();
        }

        // Send recent notifications when user connects
        return notificationService.getRecentNotifications(userId, 20);
    }

    @SubscribeMapping("/user/{userId}/unread")
    public List<NotificationResponse> subscribeToUnreadNotifications(
            @DestinationVariable String userId,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} subscribed to unread notifications", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized subscription attempt: {} trying to subscribe to {}", currentUserId, userId);
            return List.of();
        }

        // Send unread notifications when user connects
        return notificationService.getUnreadNotifications(userId,
            org.springframework.data.domain.PageRequest.of(0, 10))
            .getContent();
    }

    // ================= MESSAGE MAPPINGS =================

    @MessageMapping("/user/{userId}/mark-all-read")
    public void markAllAsRead(
            @DestinationVariable String userId,
            @Payload Map<String, Object> payload,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} requested to mark all notifications as read", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to modify notifications for {}", currentUserId, userId);
            return;
        }

        try {
            notificationService.markAllAsRead(userId);

            // Send confirmation back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/notifications-updated",
                Map.of(
                    "action", "mark-all-read",
                    "timestamp", java.time.LocalDateTime.now(),
                    "unreadCount", 0L
                )
            );

        } catch (Exception e) {
            log.error("Error marking all notifications as read for user: {}", userId, e);
            sendErrorToUser(userId, "mark-all-read", e.getMessage());
        }
    }

    @MessageMapping("/user/{userId}/mark-read")
    public void markAsRead(
            @DestinationVariable String userId,
            @Payload Map<String, Object> payload,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        String notificationId = (String) payload.get("notificationId");

        log.info("User {} requested to mark notification {} as read", currentUserId, notificationId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to modify notification for {}", currentUserId, userId);
            return;
        }

        try {
            notificationService.markAsRead(notificationId, userId);

            // Send confirmation back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/notifications-updated",
                Map.of(
                    "action", "mark-read",
                    "notificationId", notificationId,
                    "timestamp", java.time.LocalDateTime.now(),
                    "unreadCount", notificationService.getUnreadCount(userId)
                )
            );

        } catch (Exception e) {
            log.error("Error marking notification as read for user: {}, notification: {}", userId, notificationId, e);
            sendErrorToUser(userId, "mark-read", e.getMessage());
        }
    }

    @MessageMapping("/user/{userId}/delete-notification")
    public void deleteNotification(
            @DestinationVariable String userId,
            @Payload Map<String, Object> payload,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        String notificationId = (String) payload.get("notificationId");

        log.info("User {} requested to delete notification {}", currentUserId, notificationId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to delete notification for {}", currentUserId, userId);
            return;
        }

        try {
            notificationService.deleteNotification(notificationId, userId);

            // Send confirmation back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/notifications-updated",
                Map.of(
                    "action", "delete-notification",
                    "notificationId", notificationId,
                    "timestamp", java.time.LocalDateTime.now(),
                    "unreadCount", notificationService.getUnreadCount(userId)
                )
            );

        } catch (Exception e) {
            log.error("Error deleting notification for user: {}, notification: {}", userId, notificationId, e);
            sendErrorToUser(userId, "delete-notification", e.getMessage());
        }
    }

    @MessageMapping("/user/{userId}/update-preferences")
    public void updatePreferences(
            @DestinationVariable String userId,
            @Payload Map<String, Object> payload,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} requested to update preferences", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to update preferences for {}", currentUserId, userId);
            return;
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Boolean> preferences = (Map<String, Boolean>) payload.get("preferences");

            userPreferenceService.updateUserPreferences(userId, preferences);

            // Send confirmation back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/preferences-updated",
                Map.of(
                    "action", "preferences-updated",
                    "preferences", preferences,
                    "timestamp", java.time.LocalDateTime.now()
                )
            );

        } catch (Exception e) {
            log.error("Error updating preferences for user: {}", userId, e);
            sendErrorToUser(userId, "update-preferences", e.getMessage());
        }
    }

    @MessageMapping("/user/{userId}/update-quiet-hours")
    public void updateQuietHours(
            @DestinationVariable String userId,
            @Payload Map<String, Object> payload,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} requested to update quiet hours", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to update quiet hours for {}", currentUserId, userId);
            return;
        }

        try {
            Boolean enabled = (Boolean) payload.get("enabled");
            String startTime = (String) payload.get("startTime");
            String endTime = (String) payload.get("endTime");

            userPreferenceService.updateQuietHours(userId, enabled, startTime, endTime);

            // Send confirmation back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/preferences-updated",
                Map.of(
                    "action", "quiet-hours-updated",
                    "enabled", enabled,
                    "startTime", startTime,
                    "endTime", endTime,
                    "timestamp", java.time.LocalDateTime.now()
                )
            );

        } catch (Exception e) {
            log.error("Error updating quiet hours for user: {}", userId, e);
            sendErrorToUser(userId, "update-quiet-hours", e.getMessage());
        }
    }

    @MessageMapping("/user/{userId}/get-stats")
    public void getNotificationStats(
            @DestinationVariable String userId,
            @AuthenticationPrincipal Jwt jwt) {

        String currentUserId = jwt.getSubject();
        log.info("User {} requested notification stats", currentUserId);

        if (!currentUserId.equals(userId)) {
            log.warn("Unauthorized action: {} trying to get stats for {}", currentUserId, userId);
            return;
        }

        try {
            Map<String, Object> stats = userPreferenceService.getUserNotificationStats(userId);
            stats.put("unreadCount", notificationService.getUnreadCount(userId));
            stats.put("totalCount", notificationService.getTotalNotificationCount(userId));

            // Send stats back to user
            messagingTemplate.convertAndSendToUser(
                userId,
                "/queue/notification-stats",
                Map.of(
                    "action", "stats-retrieved",
                    "stats", stats,
                    "timestamp", java.time.LocalDateTime.now()
                )
            );

        } catch (Exception e) {
            log.error("Error getting notification stats for user: {}", userId, e);
            sendErrorToUser(userId, "get-stats", e.getMessage());
        }
    }

    // ================= HELPER METHODS =================

    private void sendErrorToUser(String userId, String action, String errorMessage) {
        messagingTemplate.convertAndSendToUser(
            userId,
            "/queue/error",
            Map.of(
                "action", action,
                "error", errorMessage,
                "timestamp", java.time.LocalDateTime.now()
            )
        );
    }
}