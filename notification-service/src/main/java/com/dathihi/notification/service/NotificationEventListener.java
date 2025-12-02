package com.dathihi.notification.service;

import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.Notification.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationService notificationService;
    private final UserService userService; // We'll need to create this
    private final UserPreferenceService userPreferenceService; // We'll need to create this

    // ================= BOOK NOTIFICATIONS =================

    @KafkaListener(topics = "book.created", groupId = "notification-service-group")
    public void handleBookCreated(Map<String, Object> event) {
        log.info("Received book created event: {}", event);

        try {
            Long bookId = ((Number) event.get("bookId")).longValue();
            String title = (String) event.get("title");
            String author = (String) event.get("author");
            String genre = (String) event.get("genre");
            String description = (String) event.get("description");

            // Get users interested in this genre
            List<String> interestedUsers = userService.getUsersByBookPreference(genre);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("bookId", bookId);
            metadata.put("title", title);
            metadata.put("author", author);
            metadata.put("genre", genre);
            metadata.put("actionUrl", "/books/" + bookId);

            // Create notifications for interested users
            interestedUsers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "BOOK_NEW")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.BOOK_NEW)
                            .title("Sách mới!")
                            .message(String.format("'%s' của tác giả %s đã được đăng", title, author))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing book created event", e);
        }
    }

    @KafkaListener(topics = "book.updated", groupId = "notification-service-group")
    public void handleBookUpdated(Map<String, Object> event) {
        log.info("Received book updated event: {}", event);

        try {
            Long bookId = ((Number) event.get("bookId")).longValue();
            String title = (String) event.get("title");
            String updateType = (String) event.get("updateType");

            // Get users following this book
            List<String> followers = userService.getBookFollowers(bookId);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("bookId", bookId);
            metadata.put("title", title);
            metadata.put("updateType", updateType);
            metadata.put("actionUrl", "/books/" + bookId);

            followers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "BOOK_UPDATE")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.BOOK_UPDATE)
                            .title("Cập nhật sách!")
                            .message(String.format("'%s' đã được cập nhật", title))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing book updated event", e);
        }
    }

    @KafkaListener(topics = "chapter.created", groupId = "notification-service-group")
    public void handleChapterCreated(Map<String, Object> event) {
        log.info("Received chapter created event: {}", event);

        try {
            Long chapterId = ((Number) event.get("chapterId")).longValue();
            Long bookId = ((Number) event.get("bookId")).longValue();
            String bookTitle = (String) event.get("bookTitle");
            String chapterTitle = (String) event.get("chapterTitle");
            Integer chapterNumber = (Integer) event.get("chapterNumber");

            // Get users following this book
            List<String> followers = userService.getBookFollowers(bookId);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("bookId", bookId);
            metadata.put("chapterId", chapterId);
            metadata.put("bookTitle", bookTitle);
            metadata.put("chapterTitle", chapterTitle);
            metadata.put("chapterNumber", chapterNumber);
            metadata.put("actionUrl", String.format("/books/%d/chapters/%d", bookId, chapterId));

            followers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "CHAPTER_NEW")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.CHAPTER_NEW)
                            .title("Chương mới!")
                            .message(String.format("Chương %d: '%s' của sách '%s' đã được đăng",
                                    chapterNumber, chapterTitle, bookTitle))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing chapter created event", e);
        }
    }

    // ================= MOVIE NOTIFICATIONS =================

    @KafkaListener(topics = "movie.added", groupId = "notification-service-group")
    public void handleMovieAdded(Map<String, Object> event) {
        log.info("Received movie added event: {}", event);

        try {
            Long movieId = ((Number) event.get("movieId")).longValue();
            String title = (String) event.get("title");
            String genre = (String) event.get("genre");
            String youtubeId = (String) event.get("youtubeId");
            String description = (String) event.get("description");

            // Get users interested in this genre
            List<String> interestedUsers = userService.getUsersByMoviePreference(genre);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("movieId", movieId);
            metadata.put("title", title);
            metadata.put("genre", genre);
            metadata.put("youtubeId", youtubeId);
            metadata.put("actionUrl", "/movies/" + movieId);

            // Create notifications for interested users
            interestedUsers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "MOVIE_NEW")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.MOVIE_NEW)
                            .title("Phim mới!")
                            .message(String.format("'%s' đã được thêm vào hệ thống", title))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing movie added event", e);
        }
    }

    @KafkaListener(topics = "movie.trending", groupId = "notification-service-group")
    public void handleMovieTrending(Map<String, Object> event) {
        log.info("Received movie trending event: {}", event);

        try {
            Long movieId = ((Number) event.get("movieId")).longValue();
            String title = (String) event.get("title");
            String genre = (String) event.get("genre");
            Integer viewCount = (Integer) event.get("viewCount");

            // Get users interested in this genre
            List<String> interestedUsers = userService.getUsersByMoviePreference(genre);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("movieId", movieId);
            metadata.put("title", title);
            metadata.put("genre", genre);
            metadata.put("viewCount", viewCount);
            metadata.put("actionUrl", "/movies/" + movieId);

            interestedUsers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "MOVIE_TRENDING")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.MOVIE_TRENDING)
                            .title("Phim đang hot! 🔥")
                            .message(String.format("'%s' đang rất phổ biến với %d lượt xem", title, viewCount))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing movie trending event", e);
        }
    }

    @KafkaListener(topics = "movie.premiere", groupId = "notification-service-group")
    public void handleMoviePremiere(Map<String, Object> event) {
        log.info("Received movie premiere event: {}", event);

        try {
            Long movieId = ((Number) event.get("movieId")).longValue();
            String title = (String) event.get("title");
            LocalDateTime premiereTime = LocalDateTime.parse((String) event.get("premiereTime"));

            // Get users who have marked this movie as interested
            List<String> interestedUsers = userService.getUsersInterestedInMovie(movieId);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("movieId", movieId);
            metadata.put("title", title);
            metadata.put("premiereTime", premiereTime.toString());
            metadata.put("actionUrl", "/movies/" + movieId);

            interestedUsers.forEach(userId -> {
                if (userPreferenceService.shouldReceiveNotification(userId, "MOVIE_PREMIERE")) {
                    Notification notification = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.MOVIE_PREMIERE)
                            .title("Phim sắp ra mắt! 🎟️")
                            .message(String.format("'%s' sẽ ra mắt vào lúc %s", title, premiereTime))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing movie premiere event", e);
        }
    }

    // ================= SOCIAL NOTIFICATIONS =================

    @KafkaListener(topics = "chat.messages", groupId = "notification-service-group")
    public void handleChatMessage(Map<String, Object> event) {
        log.info("Received chat message event: {}", event);

        try {
            String conversationId = (String) event.get("conversationId");
            String senderId = (String) event.get("senderId");
            String content = (String) event.get("content");

            // Extract recipient from conversationId (simple logic)
            if (conversationId != null && conversationId.startsWith("movie:")) {
                String movieId = conversationId.substring(6);

                // Get participants in this conversation
                List<String> participants = userService.getConversationParticipants(conversationId);
                participants.remove(senderId); // Don't notify sender

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("conversationId", conversationId);
                metadata.put("movieId", movieId);
                metadata.put("senderId", senderId);
                metadata.put("actionUrl", "/movies/" + movieId + "?chat=true");

                participants.forEach(userId -> {
                    if (userPreferenceService.shouldReceiveNotification(userId, "NEW_CHAT_MESSAGE")) {
                        Notification notification = Notification.builder()
                                .userId(userId)
                                .type(NotificationType.NEW_CHAT_MESSAGE)
                                .title("Tin nhắn mới")
                                .message(content.length() > 50 ? content.substring(0, 47) + "..." : content)
                                .metadata(metadata)
                                .build();

                        notificationService.createNotification(notification);
                    }
                });
            }
        } catch (Exception e) {
            log.error("Error processing chat message event", e);
        }
    }

    @KafkaListener(topics = "comment.created", groupId = "notification-service-group")
    public void handleCommentCreated(Map<String, Object> event) {
        log.info("Received comment created event: {}", event);

        try {
            Long commentId = ((Number) event.get("commentId")).longValue();
            String contentType = (String) event.get("contentType"); // "book" or "movie"
            Long contentId = ((Number) event.get("contentId")).longValue();
            String contentTitle = (String) event.get("contentTitle");
            String userId = (String) event.get("userId");
            String userName = (String) event.get("userName");
            String content = (String) event.get("commentContent");
            Integer rating = event.get("rating") != null ? ((Number) event.get("rating")).intValue() : null;

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("commentId", commentId);
            metadata.put("contentType", contentType);
            metadata.put("contentId", contentId);
            metadata.put("contentTitle", contentTitle);
            metadata.put("userId", userId);
            metadata.put("userName", userName);
            metadata.put("rating", rating);
            metadata.put("actionUrl", String.format("/%ss/%d", contentType, contentId));

            // Notify users following this content
            List<String> followers = contentType.equals("book")
                    ? userService.getBookFollowers(contentId)
                    : userService.getMovieFollowers(contentId);

            followers.forEach(followerId -> {
                if (!followerId.equals(userId) && userPreferenceService.shouldReceiveNotification(followerId, "NEW_COMMENT")) {
                    Notification notification = Notification.builder()
                            .userId(followerId)
                            .type(NotificationType.NEW_COMMENT)
                            .title("Bình luận mới 💬")
                            .message(String.format("%s đã bình luận về '%s': %s",
                                    userName, contentTitle,
                                    content.length() > 60 ? content.substring(0, 57) + "..." : content))
                            .metadata(metadata)
                            .build();

                    notificationService.createNotification(notification);
                }
            });

        } catch (Exception e) {
            log.error("Error processing comment created event", e);
        }
    }

    @KafkaListener(topics = "user.follow", groupId = "notification-service-group")
    public void handleUserFollow(Map<String, Object> event) {
        log.info("Received user follow event: {}", event);

        try {
            String followerId = (String) event.get("followerId");
            String followerName = (String) event.get("followerName");
            String followingId = (String) event.get("followingId");

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("followerId", followerId);
            metadata.put("followerName", followerName);
            metadata.put("actionUrl", "/users/" + followerId);

            if (userPreferenceService.shouldReceiveNotification(followingId, "USER_FOLLOW")) {
                Notification notification = Notification.builder()
                        .userId(followingId)
                        .type(NotificationType.USER_FOLLOW)
                        .title("Người theo dõi mới 👥")
                        .message(String.format("%s đã bắt đầu theo dõi bạn", followerName))
                        .metadata(metadata)
                        .build();

                notificationService.createNotification(notification);
            }

        } catch (Exception e) {
            log.error("Error processing user follow event", e);
        }
    }

    @KafkaListener(topics = "comment.updated", groupId = "notification-service-group")
    public void handleCommentUpdated(Map<String, Object> event) {
        log.info("Received comment updated event: {}", event);
        // Similar logic to comment.created
    }

    @KafkaListener(topics = "comment.deleted", groupId = "notification-service-group")
    public void handleCommentDeleted(Map<String, Object> event) {
        log.info("Received comment deleted event: {}", event);
        // Handle comment deletion if needed
    }
}
