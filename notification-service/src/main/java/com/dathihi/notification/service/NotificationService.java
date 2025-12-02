package com.dathihi.notification.service;

import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.Notification.NotificationType;
import com.dathihi.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final UserPreferenceService userPreferenceService;

    // ================= SINGLE NOTIFICATION OPERATIONS =================

    @Transactional
    public Notification createNotification(Notification notification) {
        log.info("Creating notification for user: {}, type: {}", notification.getUserId(), notification.getType());

        try {
            // Check user preferences
            if (!userPreferenceService.shouldReceiveNotification(notification.getUserId(), notification.getType().name())) {
                log.info("User {} has disabled notification type: {}", notification.getUserId(), notification.getType());
                return null;
            }

            Notification saved = notificationRepository.save(notification);

            // Push via WebSocket
            pushToUser(saved.getUserId(), toResponse(saved));

            // Publish event for analytics
            publishNotificationEvent("notification.created", saved);

            return saved;

        } catch (Exception e) {
            log.error("Error creating notification for user: {}", notification.getUserId(), e);
            throw new RuntimeException("Failed to create notification", e);
        }
    }

    @Transactional
    public Notification createAndSendNotification(Notification notification) {
        Notification created = createNotification(notification);

        // Schedule for push notification (non-blocking)
        if (created != null) {
            CompletableFuture.runAsync(() -> {
                // This will be implemented in Phase 3
                // sendPushNotification(created);
            });
        }

        return created;
    }

    // ================= BATCH NOTIFICATION OPERATIONS =================

    @Transactional
    public List<Notification> createBatchNotifications(List<Notification> notifications) {
        log.info("Creating batch notifications for {} users", notifications.size());

        try {
            // Filter notifications based on user preferences
            List<Notification> filteredNotifications = notifications.stream()
                .filter(notification -> userPreferenceService.shouldReceiveNotification(
                    notification.getUserId(), notification.getType().name()))
                .collect(Collectors.toList());

            List<Notification> saved = notificationRepository.saveAll(filteredNotifications);

            // Batch push via WebSocket
            saved.forEach(notification -> {
                pushToUser(notification.getUserId(), toResponse(notification));
            });

            // Publish batch event
            publishNotificationEvent("notification.batch.created", Map.of(
                "count", saved.size(),
                "type", "batch"
            ));

            log.info("Successfully created {} notifications out of {} requested", saved.size(), notifications.size());
            return saved;

        } catch (Exception e) {
            log.error("Error creating batch notifications", e);
            throw new RuntimeException("Failed to create batch notifications", e);
        }
    }

    // ================= READ OPERATIONS =================

    public Page<NotificationResponse> getUserNotifications(String userId, Pageable pageable) {
        log.debug("Getting notifications for user: {}", userId);
        return notificationRepository.findByUserIdOrderByTimestampDesc(userId, pageable)
                .map(this::toResponse);
    }

    public Page<NotificationResponse> getUnreadNotifications(String userId, Pageable pageable) {
        return notificationRepository.findByUserIdAndIsReadOrderByTimestampDesc(userId, false, pageable)
                .map(this::toResponse);
    }

    public Page<NotificationResponse> getNotificationsByType(String userId, NotificationType type, Pageable pageable) {
        return notificationRepository.findByUserIdAndTypeOrderByTimestampDesc(userId, type, pageable)
                .map(this::toResponse);
    }

    public List<NotificationResponse> getRecentNotifications(String userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "timestamp"));
        return notificationRepository.findByUserIdOrderByTimestampDesc(userId, pageable)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ================= COUNT OPERATIONS =================

    public Long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }

    public Long getNotificationCountByType(String userId, NotificationType type) {
        return notificationRepository.countByUserIdAndType(userId, type);
    }

    public Long getTotalNotificationCount(String userId) {
        return notificationRepository.countByUserId(userId);
    }

    // ================= UPDATE OPERATIONS =================

    @Transactional
    public void markAsRead(String id, String userId) {
        log.info("Marking notification {} as read for user: {}", id, userId);

        notificationRepository.findById(id).ifPresent(notification -> {
            if (notification.getUserId().equals(userId)) {
                notification.setRead(true);
                notificationRepository.save(notification);

                // Publish event for analytics
                publishNotificationEvent("notification.read", notification);
            }
        });
    }

    @Transactional
    public void markAllAsRead(String userId) {
        log.info("Marking all notifications as read for user: {}", userId);

        List<Notification> unreadNotifications = notificationRepository
                .findByUserIdAndIsReadOrderByTimestampDesc(userId, false, PageRequest.of(0, 1000))
                .getContent();

        unreadNotifications.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(unreadNotifications);

        // Publish event for analytics
        publishNotificationEvent("notification.read_all", Map.of(
            "userId", userId,
            "count", unreadNotifications.size()
        ));
    }

    @Transactional
    public void archiveNotification(String id, String userId) {
        log.info("Archiving notification {} for user: {}", id, userId);

        notificationRepository.findById(id).ifPresent(notification -> {
            if (notification.getUserId().equals(userId)) {
                notificationRepository.delete(notification);

                // Publish event for analytics
                publishNotificationEvent("notification.archived", notification);
            }
        });
    }

    // ================= DELETE OPERATIONS =================

    @Transactional
    public void deleteNotification(String id, String userId) {
        log.info("Deleting notification {} for user: {}", id, userId);

        notificationRepository.findById(id).ifPresent(notification -> {
            if (notification.getUserId().equals(userId)) {
                notificationRepository.delete(notification);

                // Publish event for analytics
                publishNotificationEvent("notification.deleted", notification);
            }
        });
    }

    @Transactional
    public void deleteAllNotifications(String userId) {
        log.info("Deleting all notifications for user: {}", userId);

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByTimestampDesc(userId, PageRequest.of(0, 1000))
                .getContent();

        notificationRepository.deleteAll(notifications);

        // Publish event for analytics
        publishNotificationEvent("notification.deleted_all", Map.of(
            "userId", userId,
            "count", notifications.size()
        ));
    }

    // ================= CLEANUP OPERATIONS =================

    @Transactional
    public void cleanupOldNotifications(int daysToKeep) {
        log.info("Cleaning up notifications older than {} days", daysToKeep);

        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysToKeep);
        List<Notification> oldNotifications = notificationRepository.findByTimestampBefore(cutoffDate);

        notificationRepository.deleteAll(oldNotifications);

        log.info("Deleted {} old notifications", oldNotifications.size());
    }

    // ================= PUSH OPERATIONS =================

    private void pushToUser(String userId, NotificationResponse notification) {
        try {
            messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/notifications",
                    notification);
            log.debug("Pushed notification to user {} via WebSocket", userId);
        } catch (Exception e) {
            log.error("Error pushing notification via WebSocket", e);
        }
    }

    // ================= EVENT PUBLISHING =================

    private void publishNotificationEvent(String eventType, Object data) {
        try {
            kafkaTemplate.send("notification.events", Map.of(
                "eventType", eventType,
                "timestamp", LocalDateTime.now(),
                "data", data
            ));
        } catch (Exception e) {
            log.error("Error publishing notification event: {}", eventType, e);
        }
    }

    // ================= CONVERSION METHODS =================

    private NotificationResponse toResponse(Notification notification) {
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

    // ================= SEARCH AND FILTERING =================

    public Page<NotificationResponse> searchNotifications(String userId, String query, Pageable pageable) {
        // Simple implementation - in production, you'd use MongoDB text search
        return notificationRepository.findByUserIdAndMessageContainingIgnoreCaseOrderByTimestampDesc(
                userId, query, pageable)
                .map(this::toResponse);
    }

    // ================= NOTIFICATION TEMPLATES =================

    public Notification createBookNewNotification(String userId, Long bookId, String title, String author) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.BOOK_NEW)
                .title("Sách mới! 📚")
                .message(String.format("'%s' của tác giả %s đã được đăng", title, author))
                .metadata(Map.of(
                    "bookId", bookId,
                    "title", title,
                    "author", author,
                    "actionUrl", "/books/" + bookId
                ))
                .build();
    }

    public Notification createMovieNewNotification(String userId, Long movieId, String title, String genre) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.MOVIE_NEW)
                .title("Phim mới! 🎬")
                .message(String.format("'%s' đã được thêm vào hệ thống", title))
                .metadata(Map.of(
                    "movieId", movieId,
                    "title", title,
                    "genre", genre,
                    "actionUrl", "/movies/" + movieId
                ))
                .build();
    }

    public Notification createChapterNewNotification(String userId, Long bookId, Long chapterId, String bookTitle, String chapterTitle, Integer chapterNumber) {
        return Notification.builder()
                .userId(userId)
                .type(NotificationType.CHAPTER_NEW)
                .title("Chương mới! 📄")
                .message(String.format("Chương %d: '%s' của sách '%s' đã được đăng", chapterNumber, chapterTitle, bookTitle))
                .metadata(Map.of(
                    "bookId", bookId,
                    "chapterId", chapterId,
                    "bookTitle", bookTitle,
                    "chapterTitle", chapterTitle,
                    "chapterNumber", chapterNumber,
                    "actionUrl", String.format("/books/%d/chapters/%d", bookId, chapterId)
                ))
                .build();
    }
}
