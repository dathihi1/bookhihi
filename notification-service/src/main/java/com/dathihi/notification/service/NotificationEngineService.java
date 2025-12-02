package com.dathihi.notification.service;

import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.Notification.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEngineService {

    private final NotificationService notificationService;
    private final UserPreferenceService userPreferenceService;
    private final UserService userService;
    private final WebSocketService webSocketService;

    // Notification queue for batching
    private final Map<String, List<Notification>> notificationQueue = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lastBatchSent = new ConcurrentHashMap<>();

    // ================= NOTIFICATION PROCESSING =================

    @Async
    public CompletableFuture<Notification> processNotificationAsync(Notification notification) {
        try {
            log.debug("Processing notification asynchronously: {}", notification.getId());

            // Validate and enrich notification
            Notification enriched = validateAndEnrichNotification(notification);

            if (enriched != null) {
                // Check user preferences and rate limiting
                if (userPreferenceService.shouldReceiveNotification(enriched.getUserId(), enriched.getType().name())) {
                    // Create notification
                    Notification created = notificationService.createNotification(enriched);

                    // Send real-time if user is online
                    if (created != null && webSocketService.isUserOnline(enriched.getUserId())) {
                        webSocketService.sendNotificationToUser(enriched.getUserId(),
                                convertToResponse(created));
                    }

                    return CompletableFuture.completedFuture(created);
                }
            }

            return CompletableFuture.completedFuture(null);

        } catch (Exception e) {
            log.error("Error processing notification asynchronously", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    public void batchNotification(List<Notification> notifications) {
        log.info("Batch processing {} notifications", notifications.size());

        try {
            // Group notifications by user
            Map<String, List<Notification>> userNotifications = notifications.stream()
                    .collect(Collectors.groupingBy(Notification::getUserId));

            // Process each user's notifications
            userNotifications.forEach((userId, userNotifs) -> {
                // Apply filtering and rate limiting
                List<Notification> filteredNotifications = userNotifs.stream()
                        .filter(notif -> userPreferenceService.shouldReceiveNotification(
                                userId, notif.getType().name()))
                        .collect(Collectors.toList());

                if (!filteredNotifications.isEmpty()) {
                    // Create batch notifications
                    List<Notification> created = notificationService.createBatchNotifications(filteredNotifications);

                    // Send real-time if user is online
                    if (webSocketService.isUserOnline(userId)) {
                        List<NotificationResponse> responses = created.stream()
                                .map(this::convertToResponse)
                                .collect(Collectors.toList());

                        responses.forEach(response ->
                                webSocketService.sendNotificationToUser(userId, response));
                    }

                    log.info("Processed {} notifications for user {}", created.size(), userId);
                }
            });

        } catch (Exception e) {
            log.error("Error processing batch notifications", e);
        }
    }

    // ================= INTELLIGENT FILTERING =================

    private Notification validateAndEnrichNotification(Notification notification) {
        try {
            // Validate required fields
            if (notification.getUserId() == null || notification.getUserId().trim().isEmpty()) {
                log.warn("Invalid notification: missing userId");
                return null;
            }

            if (notification.getType() == null) {
                log.warn("Invalid notification: missing type");
                return null;
            }

            // Set default values
            if (notification.getTitle() == null || notification.getTitle().trim().isEmpty()) {
                notification.setTitle(generateDefaultTitle(notification.getType()));
            }

            if (notification.getMessage() == null || notification.getMessage().trim().isEmpty()) {
                notification.setMessage(generateDefaultMessage(notification.getType()));
            }

            // Add metadata if missing
            if (notification.getMetadata() == null) {
                notification.setMetadata(new HashMap<>());
            }

            // Add action URL based on type if not present
            if (!notification.getMetadata().containsKey("actionUrl")) {
                String actionUrl = generateActionUrl(notification);
                if (actionUrl != null) {
                    notification.getMetadata().put("actionUrl", actionUrl);
                }
            }

            return notification;

        } catch (Exception e) {
            log.error("Error validating and enriching notification", e);
            return null;
        }
    }

    private String generateDefaultTitle(NotificationType type) {
        switch (type) {
            case BOOK_NEW:
                return "📚 Sách mới";
            case BOOK_UPDATE:
                return "📖 Cập nhật sách";
            case CHAPTER_NEW:
                return "📄 Chương mới";
            case MOVIE_NEW:
                return "🎬 Phim mới";
            case MOVIE_TRENDING:
                return "🔥 Phim đang hot";
            case MOVIE_PREMIERE:
                return "🎟️ Phim sắp ra mắt";
            case NEW_COMMENT:
                return "💬 Bình luận mới";
            case NEW_CHAT_MESSAGE:
                return "💬 Tin nhắn mới";
            case USER_FOLLOW:
                return "👥 Người theo dõi mới";
            default:
                return "ℹ️ Thông báo";
        }
    }

    private String generateDefaultMessage(NotificationType type) {
        switch (type) {
            case BOOK_NEW:
                return "Một cuốn sách mới đã được thêm vào hệ thống";
            case BOOK_UPDATE:
                return "Sách bạn theo dõi đã được cập nhật";
            case CHAPTER_NEW:
                return "Chương mới đã được đăng";
            case MOVIE_NEW:
                return "Một bộ phim mới đã được thêm vào hệ thống";
            case MOVIE_TRENDING:
                return "Phim này đang rất phổ biến";
            case MOVIE_PREMIERE:
                return "Phim sắp ra mắt, đừng bỏ lỡ!";
            case NEW_COMMENT:
                return "Có bình luận mới về nội dung bạn quan tâm";
            case NEW_CHAT_MESSAGE:
                return "Bạn có tin nhắn mới";
            case USER_FOLLOW:
                return "Có người mới bắt đầu theo dõi bạn";
            default:
                return "Bạn có thông báo mới";
        }
    }

    private String generateActionUrl(Notification notification) {
        try {
            Map<String, Object> metadata = notification.getMetadata();

            switch (notification.getType()) {
                case BOOK_NEW:
                case BOOK_UPDATE:
                    if (metadata.containsKey("bookId")) {
                        return "/books/" + metadata.get("bookId");
                    }
                    break;

                case CHAPTER_NEW:
                    if (metadata.containsKey("bookId") && metadata.containsKey("chapterId")) {
                        return String.format("/books/%s/chapters/%s",
                                metadata.get("bookId"), metadata.get("chapterId"));
                    }
                    break;

                case MOVIE_NEW:
                case MOVIE_TRENDING:
                case MOVIE_PREMIERE:
                    if (metadata.containsKey("movieId")) {
                        return "/movies/" + metadata.get("movieId");
                    }
                    break;

                case NEW_COMMENT:
                    if (metadata.containsKey("contentType") && metadata.containsKey("contentId")) {
                        return String.format("/%ss/%s",
                                metadata.get("contentType"), metadata.get("contentId"));
                    }
                    break;

                case USER_FOLLOW:
                    if (metadata.containsKey("followerId")) {
                        return "/users/" + metadata.get("followerId");
                    }
                    break;
            }

            return null;

        } catch (Exception e) {
            log.error("Error generating action URL for notification", e);
            return null;
        }
    }

    // ================= SCHEDULED OPERATIONS =================

    @Scheduled(fixedRate = 60000) // Every minute
    public void processQueuedNotifications() {
        log.debug("Processing queued notifications");

        notificationQueue.forEach((userId, notifications) -> {
            if (!notifications.isEmpty()) {
                // Check if we should send batch now
                LocalDateTime lastSent = lastBatchSent.get(userId);
                boolean shouldSend = lastSent == null ||
                        lastSent.isBefore(LocalDateTime.now().minusMinutes(1)) ||
                        notifications.size() >= 5; // Send if 5+ notifications

                if (shouldSend) {
                    List<Notification> toSend = new ArrayList<>(notifications);
                    notifications.clear();
                    lastBatchSent.put(userId, LocalDateTime.now());

                    batchNotification(toSend);
                }
            }
        });
    }

    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void cleanupQueuedNotifications() {
        log.debug("Cleaning up old queued notifications");

        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(10);

        notificationQueue.entrySet().removeIf(entry -> {
            List<Notification> notifications = entry.getValue();
            notifications.removeIf(notif ->
                    notif.getTimestamp() != null && notif.getTimestamp().isBefore(cutoff));

            if (notifications.isEmpty()) {
                lastBatchSent.remove(entry.getKey());
                return true;
            }
            return false;
        });
    }

    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void updateOnlineUsersStats() {
        try {
            Map<String, Object> stats = webSocketService.getOnlineUsersStats();
            log.info("Online users stats: {}", stats);
        } catch (Exception e) {
            log.error("Error updating online users stats", e);
        }
    }

    @Scheduled(fixedRate = 600000) // Every 10 minutes
    public void cleanupInactiveConnections() {
        try {
            webSocketService.cleanupInactiveSessions(30); // 30 minutes
        } catch (Exception e) {
            log.error("Error cleaning up inactive connections", e);
        }
    }

    @Scheduled(cron = "0 0 2 * * ?") // Every day at 2 AM
    public void performDailyMaintenance() {
        try {
            log.info("Starting daily maintenance tasks");

            // Clean up old notifications
            notificationService.cleanupOldNotifications(90); // Keep 90 days

            // Reset rate limits
            userPreferenceService.resetAllUserRateLimits();

            log.info("Daily maintenance tasks completed");

        } catch (Exception e) {
            log.error("Error during daily maintenance", e);
        }
    }

    // ================= NOTIFICATION TEMPLATES =================

    public Notification createBookNotification(String userId, Long bookId, String title, String author, String genre) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.BOOK_NEW)
                .title("📚 Sách mới!")
                .message(String.format("'%s' của tác giả %s đã được đăng", title, author))
                .metadata(Map.of(
                        "bookId", bookId.toString(),
                        "title", title,
                        "author", author,
                        "genre", genre,
                        "actionUrl", "/books/" + bookId
                ))
                .build();
    }

    public Notification createChapterNotification(String userId, Long bookId, Long chapterId, String bookTitle, String chapterTitle, Integer chapterNumber) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.CHAPTER_NEW)
                .title("📄 Chương mới!")
                .message(String.format("Chương %d: '%s' của sách '%s' đã được đăng", chapterNumber, chapterTitle, bookTitle))
                .metadata(Map.of(
                        "bookId", bookId.toString(),
                        "chapterId", chapterId.toString(),
                        "bookTitle", bookTitle,
                        "chapterTitle", chapterTitle,
                        "chapterNumber", chapterNumber,
                        "actionUrl", String.format("/books/%d/chapters/%d", bookId, chapterId)
                ))
                .build();
    }

    public Notification createMovieNotification(String userId, Long movieId, String title, String genre, String youtubeId) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.MOVIE_NEW)
                .title("🎬 Phim mới!")
                .message(String.format("'%s' đã được thêm vào hệ thống", title))
                .metadata(Map.of(
                        "movieId", movieId.toString(),
                        "title", title,
                        "genre", genre,
                        "youtubeId", youtubeId,
                        "actionUrl", "/movies/" + movieId
                ))
                .build();
    }

    public Notification createTrendingMovieNotification(String userId, Long movieId, String title, String genre, Integer viewCount) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.MOVIE_TRENDING)
                .title("🔥 Phim đang hot!")
                .message(String.format("'%s' đang rất phổ biến với %d lượt xem", title, viewCount))
                .metadata(Map.of(
                        "movieId", movieId.toString(),
                        "title", title,
                        "genre", genre,
                        "viewCount", viewCount,
                        "actionUrl", "/movies/" + movieId
                ))
                .build();
    }

    // ================= ANALYTICS =================

    public Map<String, Object> getNotificationStats(String userId, Pageable pageable) {
        try {
            Page<NotificationResponse> notifications = notificationService.getUserNotifications(userId, pageable);
            Long unreadCount = notificationService.getUnreadCount(userId);

            Map<String, Long> typeStats = new HashMap<>();
            notifications.getContent().forEach(notification -> {
                String type = notification.getType().name();
                typeStats.merge(type, 1L, Long::sum);
            });

            return Map.of(
                    "totalNotifications", notifications.getTotalElements(),
                    "unreadCount", unreadCount,
                    "readCount", notifications.getTotalElements() - unreadCount,
                    "typeDistribution", typeStats,
                    "averageNotificationsPerDay", calculateAverageNotificationsPerDay(userId),
                    "mostActiveHour", calculateMostActiveHour(userId),
                    "timestamp", LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("Error getting notification stats for user: {}", userId, e);
            return Map.of("error", e.getMessage());
        }
    }

    private double calculateAverageNotificationsPerDay(String userId) {
        // Simplified calculation - in production, you'd use historical data
        return 5.2; // Placeholder
    }

    private int calculateMostActiveHour(String userId) {
        // Simplified calculation - in production, you'd analyze actual data
        return 20; // 8 PM placeholder
    }

    // ================= HELPER METHODS =================

    private NotificationResponse convertToResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .userId(notification.getUserId())
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .isRead(notification.isRead())
                .timestamp(notification.getTimestamp())
                .metadata(notification.getMetadata())
                .build();
    }
}