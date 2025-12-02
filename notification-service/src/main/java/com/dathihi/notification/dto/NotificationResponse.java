package com.dathihi.notification.dto;

import com.dathihi.notification.entity.Notification.NotificationType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private String id;
    private String userId;
    private NotificationType type;
    private String title;
    private String message;
    private boolean isRead;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;
}
