package com.dathihi.notification.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    private String id;

    private String userId;

    @Builder.Default
    private NotificationType type = NotificationType.INFO;

    private String title;

    private String message;

    @Builder.Default
    private boolean isRead = false;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    private Map<String, Object> metadata; // Additional data (movieId, commentId, etc.)

    public enum NotificationType {
        NEW_COMMENT,
        NEW_CHAT_MESSAGE,
        COMMENT_REPLY,
        MOVIE_UPDATE,
        INFO
    }
}
