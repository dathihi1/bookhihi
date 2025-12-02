package com.dathihi.notification.service;

import com.dathihi.notification.dto.NotificationResponse;
import com.dathihi.notification.entity.Notification;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredentials;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.fcm.Fcm;
import com.google.api.services.fcm.model.Message;
import com.google.api.services.fcm.model.MulticastMessage;
import com.google.api.services.fcm.model.NotificationMessage;
import com.google.api.services.fcm.model.SendMulticastRequest;
import com.google.api.services.fcm.model.SendMulticastResponse;
import com.google.api.services.fcm.model.SendMessageRequest;
import com.google.api.services.fcm.model.SendMessageResponse;
import com.google.api.services.fcm.model.TopicMessage;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FCMPushNotificationService {

    @Value("${firebase.config.database-url:https://bookhihi-notifications.firebaseio.com}")
    private String databaseUrl;

    @Value("${firebase.config.service-account:classpath:firebase-service-account.json}")
    private String serviceAccountPath;

    private final UserDeviceService userDeviceService;
    private final NotificationAnalyticsService analyticsService;
    private FirebaseMessaging firebaseMessaging;

    @PostConstruct
    public void initialize() {
        try {
            initializeFirebase();
        } catch (Exception e) {
            log.error("Failed to initialize Firebase FCM", e);
        }
    }

    private void initializeFirebase() throws IOException {
        try {
            // Try to load service account from classpath first
            InputStream serviceAccount = null;
            String resolvedPath = serviceAccountPath;

            if (serviceAccountPath.startsWith("classpath:")) {
                String resourcePath = serviceAccountPath.substring("classpath:".length());
                serviceAccount = getClass().getClassLoader().getResourceAsStream(resourcePath);
                resolvedPath = resourcePath;
            } else {
                serviceAccount = Files.newInputStream(java.nio.file.Paths.get(serviceAccountPath));
            }

            if (serviceAccount == null) {
                log.warn("Firebase service account file not found at: {}. FCM will be disabled.", resolvedPath);
                return;
            }

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .setDatabaseUrl(databaseUrl)
                    .build();

            FirebaseApp.initializeApp(options);
            firebaseMessaging = FirebaseMessaging.getInstance();

            log.info("Firebase FCM initialized successfully");

        } catch (IOException e) {
            log.error("Failed to initialize Firebase FCM", e);
            throw e;
        }
    }

    // ================= SINGLE DEVICE PUSH =================

    @Async
    public CompletableFuture<Boolean> sendPushNotificationToDevice(
            String userId,
            String deviceToken,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {
            try {
                if (firebaseMessaging == null) {
                    log.warn("FCM not initialized, skipping push notification to user: {}", userId);
                    return false;
                }

                com.google.firebase.messaging.Message message = createFCMMessage(deviceToken, notification);
                String messageId = firebaseMessaging.send(message);

                log.info("Push notification sent successfully. User: {}, Device: {}, MessageId: {}, Title: {}",
                        userId, deviceToken.substring(0, Math.min(10, deviceToken.length())) + "...",
                        messageId, notification.getTitle());

                // Track analytics
                analyticsService.trackPushNotificationSent(userId, deviceToken, notification, messageId);

                return true;

            } catch (FirebaseMessagingException e) {
                log.error("Failed to send push notification to user: {}, device: {}, error: {}",
                        userId, deviceToken.substring(0, Math.min(10, deviceToken.length())) + "...", e.getMessage());

                // Handle device token invalidation
                if (isDeviceTokenInvalid(e)) {
                    log.info("Device token is invalid, removing from user devices");
                    userDeviceService.removeDeviceToken(userId, deviceToken);
                }

                // Track analytics
                analyticsService.trackPushNotificationFailed(userId, deviceToken, notification, e.getMessage());

                return false;

            } catch (Exception e) {
                log.error("Unexpected error sending push notification to user: {}", userId, e);
                analyticsService.trackPushNotificationFailed(userId, deviceToken, notification, e.getMessage());
                return false;
            }
        });
    }

    @Async
    public CompletableFuture<Boolean> sendPushNotificationToUser(String userId, NotificationResponse notification) {
        try {
            List<String> deviceTokens = userDeviceService.getUserDeviceTokens(userId);

            if (deviceTokens.isEmpty()) {
                log.debug("No device tokens found for user: {}", userId);
                return CompletableFuture.completedFuture(false);
            }

            log.info("Sending push notification to {} devices for user: {}", deviceTokens.size(), userId);

            // Send to all user's devices
            List<CompletableFuture<Boolean>> futures = deviceTokens.stream()
                    .map(deviceToken -> sendPushNotificationToDevice(userId, deviceToken, notification))
                    .collect(Collectors.toList());

            // Wait for all to complete and return success if at least one succeeded
            CompletableFuture<Void> allFutures = CompletableFuture.allOf(
                    futures.toArray(new CompletableFuture[0]));

            return allFutures.thenApply(v ->
                futures.stream().anyMatch(CompletableFuture::join)
            ).exceptionally(throwable -> {
                log.error("Error in batch push notification for user: {}", userId, throwable);
                return false;
            });

        } catch (Exception e) {
            log.error("Error sending push notification to user: {}", userId, e);
            return CompletableFuture.completedFuture(false);
        }
    }

    @Async
    public CompletableFuture<Map<String, Boolean>> sendPushNotificationToMultipleUsers(
            Map<String, List<String>> userDeviceTokens,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {
            Map<String, Boolean> results = new HashMap<>();

            userDeviceTokens.forEach((userId, deviceTokens) -> {
                try {
                    if (deviceTokens.isEmpty()) {
                        results.put(userId, false);
                        return;
                    }

                    log.info("Sending push notification to {} devices for user: {}", deviceTokens.size(), userId);

                    // Create multicast message
                    MulticastMessage multicastMessage = createFCMMulticastMessage(deviceTokens, notification);

                    if (firebaseMessaging != null) {
                        BatchResponse response = firebaseMessaging.sendMulticast(multicastMessage);

                        log.info("Multicast push notification sent to user: {}, Success: {}, Failure: {}",
                                userId, response.getSuccessCount(), response.getFailureCount());

                        // Handle failed tokens
                        response.getResponses().forEach(fcmResponse -> {
                            if (!fcmResponse.isSuccessful()) {
                                Exception exception = fcmResponse.getException();
                                if (exception != null && isDeviceTokenInvalid(exception)) {
                                    String failedToken = extractTokenFromResponse(fcmResponse);
                                    if (failedToken != null) {
                                        userDeviceService.removeDeviceToken(userId, failedToken);
                                    }
                                }
                            }
                        });

                        results.put(userId, response.getSuccessCount() > 0);

                    } else {
                        results.put(userId, false);
                    }

                } catch (Exception e) {
                    log.error("Error sending multicast push notification to user: {}", userId, e);
                    results.put(userId, false);
                }
            });

            return results;

        });
    }

    // ================= TOPIC-BASED PUSH =================

    @Async
    public CompletableFuture<Boolean> sendPushNotificationToTopic(
            String topic,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {
            try {
                if (firebaseMessaging == null) {
                    log.warn("FCM not initialized, skipping topic notification to: {}", topic);
                    return false;
                }

                TopicMessage topicMessage = createFCMTopicMessage(topic, notification);
                String messageId = firebaseMessaging.send(topicMessage);

                log.info("Topic push notification sent successfully. Topic: {}, MessageId: {}, Title: {}",
                        topic, messageId, notification.getTitle());

                // Track analytics
                analyticsService.trackTopicNotificationSent(topic, notification, messageId);

                return true;

            } catch (FirebaseMessagingException e) {
                log.error("Failed to send topic notification to: {}, error: {}", topic, e.getMessage());
                analyticsService.trackTopicNotificationFailed(topic, notification, e.getMessage());
                return false;

            } catch (Exception e) {
                log.error("Unexpected error sending topic notification to: {}", topic, e);
                analyticsService.trackTopicNotificationFailed(topic, notification, e.getMessage());
                return false;
            }
        });
    }

    @Async
    public CompletableFuture<Boolean> sendPushNotificationToMultipleTopics(
            List<String> topics,
            NotificationResponse notification) {

        return CompletableFuture.supplyAsync(() -> {
            List<CompletableFuture<Boolean>> futures = topics.stream()
                    .map(topic -> sendPushNotificationToTopic(topic, notification))
                    .collect(Collectors.toList());

            return futures.stream()
                    .map(CompletableFuture::join)
                    .collect(Collectors.toList())
                    .stream()
                    .anyMatch(success -> success);

        });
    }

    // ================= BULK OPERATIONS =================

    @Async
    public CompletableFuture<Map<String, Integer>> sendBulkPushNotifications(
            List<Map<String, Object>> notificationRequests) {

        return CompletableFuture.supplyAsync(() -> {
            Map<String, Integer> results = new HashMap<>();
            int successCount = 0;
            int failureCount = 0;

            for (Map<String, Object> request : notificationRequests) {
                try {
                    String userId = (String) request.get("userId");
                    NotificationResponse notification = (NotificationResponse) request.get("notification");

                    if (userId != null && notification != null) {
                        Boolean success = sendPushNotificationToUser(userId, notification).join();
                        if (success) {
                            successCount++;
                        } else {
                            failureCount++;
                        }
                    }

                } catch (Exception e) {
                    log.error("Error processing bulk notification request", e);
                    failureCount++;
                }
            }

            results.put("success", successCount);
            results.put("failure", failureCount);
            results.put("total", successCount + failureCount);

            return results;

        });
    }

    // ================= MESSAGE CREATION =================

    private com.google.firebase.messaging.Message createFCMMessage(
            String deviceToken,
            NotificationResponse notification) {

        com.google.firebase.messaging.Notification androidNotification = com.google.firebase.messaging.Notification.builder()
                .setTitle(notification.getTitle())
                .setBody(notification.getMessage())
                .setImage(getImageUrl(notification))
                .build();

        com.google.firebase.messaging.ApnsConfig apnsConfig = com.google.firebase.messaging.ApnsConfig.builder()
                .setAps(com.google.firebase.messaging.Aps.builder()
                        .setSound("default")
                        .setBadge(getUnreadBadgeCount(notification.getUserId()))
                        .setContentAvailable(true)
                        .build())
                .build();

        com.google.firebase.messaging.AndroidConfig androidConfig = com.google.firebase.messaging.AndroidConfig.builder()
                .setTtl(getTTLForNotificationType(notification.getType().name()))
                .setPriority(getPriorityForNotificationType(notification.getType().name()))
                .setNotification(com.google.firebase.messaging.AndroidNotification.builder()
                        .setColor(getColorForNotificationType(notification.getType().name()))
                        .setIcon(getIconForNotificationType(notification.getType().name()))
                        .setClickAction(getActionUrl(notification))
                        .build())
                .build();

        return com.google.firebase.messaging.Message.builder()
                .setToken(deviceToken)
                .setNotification(androidNotification)
                .setApnsConfig(apnsConfig)
                .setAndroidConfig(androidConfig)
                .putAllData(createNotificationData(notification))
                .build();
    }

    private MulticastMessage createFCMMulticastMessage(
            List<String> deviceTokens,
            NotificationResponse notification) {

        com.google.firebase.messaging.Notification androidNotification = com.google.firebase.messaging.Notification.builder()
                .setTitle(notification.getTitle())
                .setBody(notification.getMessage())
                .setImage(getImageUrl(notification))
                .build();

        com.google.firebase.messaging.AndroidConfig androidConfig = com.google.firebase.messaging.AndroidConfig.builder()
                .setTtl(getTTLForNotificationType(notification.getType().name()))
                .setPriority(getPriorityForNotificationType(notification.getType().name()))
                .setNotification(com.google.firebase.messaging.AndroidNotification.builder()
                        .setColor(getColorForNotificationType(notification.getType().name()))
                        .setIcon(getIconForNotificationType(notification.getType().name()))
                        .setClickAction(getActionUrl(notification))
                        .build())
                .build();

        return MulticastMessage.builder()
                .addAllTokens(deviceTokens)
                .setNotification(androidNotification)
                .setAndroidConfig(androidConfig)
                .putAllData(createNotificationData(notification))
                .build();
    }

    private TopicMessage createFCMTopicMessage(
            String topic,
            NotificationResponse notification) {

        com.google.firebase.messaging.Notification androidNotification = com.google.firebase.messaging.Notification.builder()
                .setTitle(notification.getTitle())
                .setBody(notification.getMessage())
                .setImage(getImageUrl(notification))
                .build();

        com.google.firebase.messaging.AndroidConfig androidConfig = com.google.firebase.messaging.AndroidConfig.builder()
                .setTtl(getTTLForNotificationType(notification.getType().name()))
                .setPriority(getPriorityForNotificationType(notification.getType().name()))
                .setNotification(com.google.firebase.messaging.AndroidNotification.builder()
                        .setColor(getColorForNotificationType(notification.getType().name()))
                        .setIcon(getIconForNotificationType(notification.getType().name()))
                        .setClickAction(getActionUrl(notification))
                        .build())
                .build();

        return TopicMessage.builder()
                .setTopic(topic)
                .setNotification(androidNotification)
                .setAndroidConfig(androidConfig)
                .putAllData(createNotificationData(notification))
                .build();
    }

    // ================= CONFIGURATION HELPERS =================

    private Map<String, String> createNotificationData(NotificationResponse notification) {
        Map<String, String> data = new HashMap<>();
        data.put("type", notification.getType().name());
        data.put("notificationId", notification.getId());
        data.put("userId", notification.getUserId());
        data.put("timestamp", notification.getTimestamp().toString());
        data.put("click_action", getActionUrl(notification));

        // Add metadata
        if (notification.getMetadata() != null) {
            notification.getMetadata().forEach((key, value) -> {
                if (value != null) {
                    data.put(key, value.toString());
                }
            });
        }

        return data;
    }

    private String getImageUrl(NotificationResponse notification) {
        if (notification.getMetadata() != null) {
            Object imageUrl = notification.getMetadata().get("imageUrl");
            if (imageUrl != null) {
                return imageUrl.toString();
            }

            // Check for movie/poster or book/cover
            Object movieId = notification.getMetadata().get("movieId");
            Object bookId = notification.getMetadata().get("bookId");

            if (movieId != null) {
                return String.format("/api/movies/%s/poster", movieId);
            } else if (bookId != null) {
                return String.format("/api/books/%s/cover", bookId);
            }
        }
        return null;
    }

    private String getActionUrl(NotificationResponse notification) {
        if (notification.getMetadata() != null) {
            Object actionUrl = notification.getMetadata().get("actionUrl");
            if (actionUrl != null) {
                return actionUrl.toString();
            }
        }
        return "/";
    }

    private int getUnreadBadgeCount(String userId) {
        // This would typically come from a service call
        // For now, return a placeholder
        return 1;
    }

    private long getTTLForNotificationType(String type) {
        switch (type) {
            case "BOOK_NEW":
            case "MOVIE_NEW":
            case "MOVIE_PREMIERE":
                return TimeUnit.DAYS.toMillis(7); // 7 days
            case "CHAPTER_NEW":
            case "NEW_COMMENT":
            case "NEW_CHAT_MESSAGE":
                return TimeUnit.DAYS.toMillis(3); // 3 days
            case "MOVIE_TRENDING":
            case "SYSTEM_UPDATE":
                return TimeUnit.DAYS.toMillis(1); // 1 day
            default:
                return TimeUnit.DAYS.toMillis(2); // 2 days
        }
    }

    private String getPriorityForNotificationType(String type) {
        switch (type) {
            case "MOVIE_PREMIERE":
            case "SYSTEM_UPDATE":
            case "NEW_CHAT_MESSAGE":
                return "high";
            case "BOOK_NEW":
            case "MOVIE_NEW":
            case "CHAPTER_NEW":
                return "normal";
            default:
                return "default";
        }
    }

    private String getColorForNotificationType(String type) {
        switch (type) {
            case "BOOK_NEW":
            case "CHAPTER_NEW":
                return "#2196F3"; // Blue
            case "MOVIE_NEW":
            case "MOVIE_TRENDING":
            case "MOVIE_PREMIERE":
                return "#F44336"; // Red
            case "NEW_COMMENT":
            case "NEW_CHAT_MESSAGE":
                return "#4CAF50"; // Green
            case "USER_FOLLOW":
                return "#9C27B0"; // Purple
            case "SYSTEM_UPDATE":
                return "#FF9800"; // Orange
            default:
                return "#757575"; // Gray
        }
    }

    private String getIconForNotificationType(String type) {
        switch (type) {
            case "BOOK_NEW":
            case "CHAPTER_NEW":
                return "ic_book_notification";
            case "MOVIE_NEW":
            case "MOVIE_TRENDING":
            case "MOVIE_PREMIERE":
                return "ic_movie_notification";
            case "NEW_COMMENT":
                return "ic_comment_notification";
            case "NEW_CHAT_MESSAGE":
                return "ic_chat_notification";
            case "USER_FOLLOW":
                return "ic_follow_notification";
            case "SYSTEM_UPDATE":
                return "ic_system_notification";
            default:
                return "ic_default_notification";
        }
    }

    // ================= ERROR HANDLING =================

    private boolean isDeviceTokenInvalid(Exception exception) {
        if (exception instanceof FirebaseMessagingException) {
            FirebaseMessagingException fcmException = (FirebaseMessagingException) exception;
            String errorCode = fcmException.getMessagingErrorCode().toString();

            return errorCode.equals("UNREGISTERED") ||
                   errorCode.equals("INVALID_ARGUMENT") ||
                   errorCode.equals("SENDER_ID_MISMATCH");
        }
        return false;
    }

    private String extractTokenFromResponse(SendMessageResponse response) {
        // Extract token from response if available
        // This depends on the FCM response structure
        return null; // Placeholder implementation
    }

    // ================= HEALTH CHECK =================

    public boolean isFCMAvailable() {
        return firebaseMessaging != null;
    }

    public Map<String, Object> getFCMStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("available", isFCMAvailable());
        status.put("databaseUrl", databaseUrl);
        status.put("serviceAccountPath", serviceAccountPath);
        status.put("timestamp", new Date());
        return status;
    }
}