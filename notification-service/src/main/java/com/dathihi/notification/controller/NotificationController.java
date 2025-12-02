package com.dathihi.notification.controller;

import com.dathihi.notification.dto.ApiResponse;
import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ApiResponse<Page<NotificationResponse>> getNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = jwt.getSubject();
        log.info("Getting notifications for user: {}", userId);

        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> notifications = notificationService.getUserNotifications(userId, pageable);

        return ApiResponse.<Page<NotificationResponse>>builder()
                .message("Notifications retrieved successfully")
                .result(notifications)
                .build();
    }

    @GetMapping("/unread")
    public ApiResponse<Page<NotificationResponse>> getUnreadNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = jwt.getSubject();
        log.info("Getting unread notifications for user: {}", userId);

        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> notifications = notificationService.getUnreadNotifications(userId, pageable);

        return ApiResponse.<Page<NotificationResponse>>builder()
                .message("Unread notifications retrieved successfully")
                .result(notifications)
                .build();
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(@AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("Getting unread count for user: {}", userId);

        Long count = notificationService.getUnreadCount(userId);

        return ApiResponse.<Long>builder()
                .message("Unread count retrieved successfully")
                .result(count)
                .build();
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> markAsRead(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("Marking notification {} as read", id);

        notificationService.markAsRead(id, userId);

        return ApiResponse.<Void>builder()
                .message("Notification marked as read")
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteNotification(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("Deleting notification {}", id);

        notificationService.deleteNotification(id, userId);

        return ApiResponse.<Void>builder()
                .message("Notification deleted successfully")
                .build();
    }
}
