package com.dathihi.notification.service;

import com.dathihi.notification.dto.NotificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketService {

    private final SimpMessageSendingOperations messagingTemplate;
    private final NotificationService notificationService;

    // Track connected users and their sessions
    private final Map<String, List<String>> userSessions = new ConcurrentHashMap<>();
    private final Map<String, String> sessionUsers = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> userLastSeen = new ConcurrentHashMap<>();

    // ================= CONNECTION MANAGEMENT =================

    public void userConnected(String userId, String sessionId) {
        log.info("User {} connected with session {}", userId, sessionId);

        // Track session for user
        userSessions.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(sessionId);
        sessionUsers.put(sessionId, userId);
        userLastSeen.put(userId, LocalDateTime.now());

        // Send unread count
        Long unreadCount = notificationService.getUnreadCount(userId);
        sendUnreadCount(userId, unreadCount);

        // Send recent notifications
        List<NotificationResponse> recentNotifications = notificationService.getRecentNotifications(userId, 5);
        if (!recentNotifications.isEmpty()) {
            sendRecentNotifications(userId, recentNotifications);
        }

        // Publish user connected event
        publishUserEvent(userId, "connected", Map.of(
            "sessionId", sessionId,
            "unreadCount", unreadCount,
            "timestamp", LocalDateTime.now()
        ));
    }

    public void userDisconnected(String userId, String sessionId) {
        log.info("User {} disconnected with session {}", userId, sessionId);

        // Remove session
        List<String> sessions = userSessions.get(userId);
        if (sessions != null) {
            sessions.remove(sessionId);
            if (sessions.isEmpty()) {
                userSessions.remove(userId);
                userLastSeen.remove(userId);

                // Publish user disconnected event
                publishUserEvent(userId, "disconnected", Map.of(
                    "sessionId", sessionId,
                    "timestamp", LocalDateTime.now()
                ));
            }
        }

        sessionUsers.remove(sessionId);
    }

    public boolean isUserOnline(String userId) {
        List<String> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    public int getUserSessionCount(String userId) {
        List<String> sessions = userSessions.get(userId);
        return sessions != null ? sessions.size() : 0;
    }

    // ================= NOTIFICATION DELIVERY =================

    public void sendNotificationToUser(String userId, NotificationResponse notification) {
        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/notifications",
                    Map.of(
                        "type", "notification",
                        "data", notification,
                        "timestamp", LocalDateTime.now()
                    )
                );

                log.debug("Sent notification {} to user {}", notification.getId(), userId);

            } catch (Exception e) {
                log.error("Error sending notification to user: {}", userId, e);
            }
        } else {
            log.debug("User {} is offline, notification will be delivered when they connect", userId);
        }
    }

    public void sendNotificationToMultipleUsers(List<String> userIds, NotificationResponse notification) {
        userIds.parallelStream().forEach(userId -> sendNotificationToUser(userId, notification));
    }

    public void broadcastNotification(NotificationResponse notification) {
        try {
            messagingTemplate.convertAndSend(
                "/topic/broadcast",
                Map.of(
                    "type", "broadcast",
                    "data", notification,
                    "timestamp", LocalDateTime.now()
                )
            );

            log.info("Broadcast notification: {}", notification.getTitle());

        } catch (Exception e) {
            log.error("Error broadcasting notification", e);
        }
    }

    // ================= STATUS UPDATES =================

    public void sendUnreadCount(String userId, Long unreadCount) {
        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/unread-count",
                    Map.of(
                        "type", "unread-count",
                        "count", unreadCount,
                        "timestamp", LocalDateTime.now()
                    )
                );
            } catch (Exception e) {
                log.error("Error sending unread count to user: {}", userId, e);
            }
        }
    }

    public void sendRecentNotifications(String userId, List<NotificationResponse> notifications) {
        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/recent-notifications",
                    Map.of(
                        "type", "recent-notifications",
                        "data", notifications,
                        "timestamp", LocalDateTime.now()
                    )
                );
            } catch (Exception e) {
                log.error("Error sending recent notifications to user: {}", userId, e);
            }
        }
    }

    public void sendNotificationStatusUpdate(String userId, String notificationId, String status) {
        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/notification-status",
                    Map.of(
                        "type", "status-update",
                        "notificationId", notificationId,
                        "status", status,
                        "timestamp", LocalDateTime.now()
                    )
                );
            } catch (Exception e) {
                log.error("Error sending status update to user: {}", userId, e);
            }
        }
    }

    public void sendPreferencesUpdate(String userId, Map<String, Object> preferences) {
        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/preferences-updated",
                    Map.of(
                        "type", "preferences-updated",
                        "data", preferences,
                        "timestamp", LocalDateTime.now()
                    )
                );
            } catch (Exception e) {
                log.error("Error sending preferences update to user: {}", userId, e);
            }
        }
    }

    // ================= SYSTEM NOTIFICATIONS =================

    public void sendSystemNotification(String message, String type, List<String> userIds) {
        Map<String, Object> systemNotification = Map.of(
            "type", "system-notification",
            "message", message,
            "notificationType", type,
            "timestamp", LocalDateTime.now()
        );

        if (userIds != null && !userIds.isEmpty()) {
            // Send to specific users
            userIds.forEach(userId -> {
                if (isUserOnline(userId)) {
                    try {
                        messagingTemplate.convertAndSendToUser(
                            userId,
                            "/queue/system",
                            systemNotification
                        );
                    } catch (Exception e) {
                        log.error("Error sending system notification to user: {}", userId, e);
                    }
                }
            });
        } else {
            // Broadcast to all connected users
            try {
                messagingTemplate.convertAndSend(
                    "/topic/system",
                    systemNotification
                );
            } catch (Exception e) {
                log.error("Error broadcasting system notification", e);
            }
        }
    }

    // ================= USER ACTIVITY TRACKING =================

    public void updateUserActivity(String userId, String activity) {
        userLastSeen.put(userId, LocalDateTime.now());

        if (isUserOnline(userId)) {
            try {
                messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/activity",
                    Map.of(
                        "type", "activity-update",
                        "activity", activity,
                        "timestamp", LocalDateTime.now()
                    )
                );
            } catch (Exception e) {
                log.error("Error sending activity update to user: {}", userId, e);
            }
        }
    }

    // ================= ADMIN FEATURES =================

    public Map<String, Object> getOnlineUsersStats() {
        return Map.of(
            "totalOnlineUsers", userSessions.size(),
            "totalSessions", sessionUsers.size(),
            "onlineUsers", userSessions.keySet(),
            "userSessions", new ConcurrentHashMap<>(userSessions),
            "timestamp", LocalDateTime.now()
        );
    }

    public void sendMessageToOnlineUsers(String message, List<String> userIds) {
        userIds.forEach(userId -> {
            if (isUserOnline(userId)) {
                try {
                    messagingTemplate.convertAndSendToUser(
                        userId,
                        "/queue/admin-message",
                        Map.of(
                            "type", "admin-message",
                            "message", message,
                            "timestamp", LocalDateTime.now()
                        )
                    );
                } catch (Exception e) {
                    log.error("Error sending admin message to user: {}", userId, e);
                }
            }
        });
    }

    // ================= EVENT PUBLISHING =================

    private void publishUserEvent(String userId, String eventType, Map<String, Object> data) {
        try {
            // This would publish to Kafka for analytics
            log.info("User event: {} - {}", eventType, data);
        } catch (Exception e) {
            log.error("Error publishing user event", e);
        }
    }

    // ================= CLEANUP =================

    public void cleanupInactiveSessions(int maxInactiveMinutes) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(maxInactiveMinutes);

        userLastSeen.entrySet().removeIf(entry -> {
            if (entry.getValue().isBefore(cutoff)) {
                String userId = entry.getKey();
                List<String> sessions = userSessions.get(userId);
                if (sessions != null) {
                    sessions.forEach(sessionId -> sessionUsers.remove(sessionId));
                    userSessions.remove(userId);
                }
                log.info("Cleaned up inactive user: {}", userId);
                return true;
            }
            return false;
        });
    }
}