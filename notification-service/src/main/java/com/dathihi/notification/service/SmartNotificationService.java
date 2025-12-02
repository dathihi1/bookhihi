package com.dathihi.notification.service;

import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmartNotificationService {

    private final NotificationService notificationService;
    private final UserPreferenceService userPreferenceService;
    private final UserService userService;
    private final NotificationAnalyticsService analyticsService;
    private final RecommendationEngine recommendationEngine;

    // Smart notification cache
    private final Map<String, List<Map<String, Object>>> smartNotificationCache = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> lastRecommendationTime = new ConcurrentHashMap<>();

    // ================= PERSONALIZED RECOMMENDATIONS =================

    @Async
    public void generatePersonalizedBookRecommendations(String userId) {
        try {
            log.debug("Generating personalized book recommendations for user: {}", userId);

            // Get user's reading history and preferences
            Map<String, Object> userProfile = userService.getUserProfile(userId);
            @SuppressWarnings("unchecked")
            List<String> bookGenres = (List<String>) ((Map<String, Object>) userProfile.get("preferences")).get("bookGenres");
            @SuppressWarnings("unchecked")
            List<String> favoriteAuthors = (List<String>) ((Map<String, Object>) userProfile.get("preferences")).get("favoriteAuthors");

            // Generate recommendations using multiple algorithms
            List<Map<String, Object>> recommendations = new ArrayList<>();

            // 1. Collaborative filtering recommendations
            recommendations.addAll(recommendationEngine.getCollaborativeBookRecommendations(userId, 5));

            // 2. Content-based filtering
            recommendations.addAll(recommendationEngine.getContentBasedBookRecommendations(userId, bookGenres, 5));

            // 3. Trending books in user's preferred genres
            recommendations.addAll(recommendationEngine.getTrendingBooksByGenres(bookGenres, 3));

            // 4. New releases by favorite authors
            if (favoriteAuthors != null && !favoriteAuthors.isEmpty()) {
                recommendations.addAll(recommendationEngine.getNewBooksByAuthors(favoriteAuthors, 2));
            }

            // Remove duplicates and sort by relevance score
            List<Map<String, Object>> uniqueRecommendations = recommendations.stream()
                    .distinct()
                    .sorted((a, b) -> Double.compare(
                            (Double) b.getOrDefault("relevanceScore", 0.0),
                            (Double) a.getOrDefault("relevanceScore", 0.0)))
                    .limit(10)
                    .collect(Collectors.toList());

            // Cache recommendations
            smartNotificationCache.put(userId + ":books", uniqueRecommendations);
            lastRecommendationTime.put(userId + ":books", LocalDateTime.now());

            // Create notifications for top recommendations
            createRecommendationNotifications(userId, uniqueRecommendations.subList(0, Math.min(3, uniqueRecommendations.size())), "BOOK");

            log.info("Generated {} book recommendations for user: {}", uniqueRecommendations.size(), userId);

        } catch (Exception e) {
            log.error("Error generating book recommendations for user: {}", userId, e);
        }
    }

    @Async
    public void generatePersonalizedMovieRecommendations(String userId) {
        try {
            log.debug("Generating personalized movie recommendations for user: {}", userId);

            // Get user's viewing history and preferences
            Map<String, Object> userProfile = userService.getUserProfile(userId);
            @SuppressWarnings("unchecked")
            List<String> movieGenres = (List<String>) ((Map<String, Object>) userProfile.get("preferences")).get("movieGenres");
            @SuppressWarnings("unchecked")
            List<String> favoriteDirectors = (List<String>) ((Map<String, Object>) userProfile.get("preferences")).get("favoriteDirectors");

            // Generate recommendations
            List<Map<String, Object>> recommendations = new ArrayList<>();

            // 1. Collaborative filtering
            recommendations.addAll(recommendationEngine.getCollaborativeMovieRecommendations(userId, 5));

            // 2. Content-based filtering
            recommendations.addAll(recommendationEngine.getContentBasedMovieRecommendations(userId, movieGenres, 5));

            // 3. Trending movies
            recommendations.addAll(recommendationEngine.getTrendingMoviesByGenres(movieGenres, 3));

            // 4. Upcoming releases by favorite directors
            if (favoriteDirectors != null && !favoriteDirectors.isEmpty()) {
                recommendations.addAll(recommendationEngine.getUpcomingMoviesByDirectors(favoriteDirectors, 2));
            }

            // Remove duplicates and sort
            List<Map<String, Object>> uniqueRecommendations = recommendations.stream()
                    .distinct()
                    .sorted((a, b) -> Double.compare(
                            (Double) b.getOrDefault("relevanceScore", 0.0),
                            (Double) a.getOrDefault("relevanceScore", 0.0)))
                    .limit(10)
                    .collect(Collectors.toList());

            // Cache recommendations
            smartNotificationCache.put(userId + ":movies", uniqueRecommendations);
            lastRecommendationTime.put(userId + ":movies", LocalDateTime.now());

            // Create notifications
            createRecommendationNotifications(userId, uniqueRecommendations.subList(0, Math.min(3, uniqueRecommendations.size())), "MOVIE");

            log.info("Generated {} movie recommendations for user: {}", uniqueRecommendations.size(), userId);

        } catch (Exception e) {
            log.error("Error generating movie recommendations for user: {}", userId, e);
        }
    }

    // ================= BEHAVIOR-BASED NOTIFICATIONS =================

    @Async
    public void generateReadingReminderNotifications(String userId) {
        try {
            log.debug("Generating reading reminder notifications for user: {}", userId);

            // Get user's reading behavior
            Map<String, Object> readingStats = analyticsService.getUserEngagementStats(userId);
            Double avgReadingTime = (Double) readingStats.get("averageReadingTime");
            LocalDateTime lastReadingSession = (LocalDateTime) readingStats.get("lastReadingSession");

            // Check if user needs reading reminder
            boolean needsReminder = shouldSendReadingReminder(avgReadingTime, lastReadingSession);

            if (needsReminder) {
                // Get books user was reading
                List<Map<String, Object>> currentBooks = getCurrentReadingBooks(userId);

                for (Map<String, Object> book : currentBooks) {
                    Notification reminder = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.READING_REMINDER)
                            .title("Tiếp tục đọc nhé! 📚")
                            .message(String.format("Bạn đang đọc '%s'. Hãy quay lại để đọc tiếp nhé!",
                                    book.get("title")))
                            .metadata(Map.of(
                                    "bookId", book.get("id"),
                                    "chapterId", book.get("currentChapterId"),
                                    "progress", book.get("progress"),
                                    "actionUrl", String.format("/books/%s/chapters/%s", book.get("id"), book.get("currentChapterId"))
                            ))
                            .build();

                    notificationService.createAndSendNotification(reminder);
                }

                log.info("Sent reading reminder to user: {} for {} books", userId, currentBooks.size());
            }

        } catch (Exception e) {
            log.error("Error generating reading reminder for user: {}", userId, e);
        }
    }

    @Async
    public void generateViewingReminderNotifications(String userId) {
        try {
            log.debug("Generating viewing reminder notifications for user: {}", userId);

            // Get user's viewing behavior
            Map<String, Object> viewingStats = analyticsService.getUserEngagementStats(userId);
            Double avgViewingTime = (Double) viewingStats.get("averageViewingTime");
            LocalDateTime lastViewingSession = (LocalDateTime) viewingStats.get("lastViewingSession");

            // Check if user needs viewing reminder
            boolean needsReminder = shouldSendViewingReminder(avgViewingTime, lastViewingSession);

            if (needsReminder) {
                // Get movies user was watching
                List<Map<String, Object>> currentMovies = getCurrentWatchingMovies(userId);

                for (Map<String, Object> movie : currentMovies) {
                    Notification reminder = Notification.builder()
                            .userId(userId)
                            .type(NotificationType.VIEWING_REMINDER)
                            .title("Tiếp tục xem nhé! 🎬")
                            .message(String.format("Bạn đang xem '%s'. Hãy quay lại để xem tiếp nhé!",
                                    movie.get("title")))
                            .metadata(Map.of(
                                    "movieId", movie.get("id"),
                                    "youtubeId", movie.get("youtubeId"),
                                    "progress", movie.get("progress"),
                                    "actionUrl", String.format("/movies/%s", movie.get("id"))
                            ))
                            .build();

                    notificationService.createAndSendNotification(reminder);
                }

                log.info("Sent viewing reminder to user: {} for {} movies", userId, currentMovies.size());
            }

        } catch (Exception e) {
            log.error("Error generating viewing reminder for user: {}", userId, e);
        }
    }

    // ================= PREDICTIVE NOTIFICATIONS =================

    @Async
    public void generatePredictiveNotifications(String userId) {
        try {
            log.debug("Generating predictive notifications for user: {}", userId);

            // Analyze user patterns
            Map<String, Object> userPatterns = analyzeUserPatterns(userId);

            // Predict next actions
            List<Map<String, Object>> predictions = generatePredictions(userPatterns);

            for (Map<String, Object> prediction : predictions) {
                String predictionType = (String) prediction.get("type");
                Double confidence = (Double) prediction.get("confidence");

                if (confidence > 0.7) { // Only high confidence predictions
                    Notification predictiveNotif = createPredictiveNotification(userId, prediction);
                    if (predictiveNotif != null) {
                        notificationService.createAndSendNotification(predictiveNotif);
                    }
                }
            }

            log.info("Generated {} predictions for user: {} with high confidence", predictions.size(), userId);

        } catch (Exception e) {
            log.error("Error generating predictive notifications for user: {}", userId, e);
        }
    }

    // ================= SCHEDULED SMART NOTIFICATIONS =================

    @Scheduled(fixedRate = 3600000) // Every hour
    public void processScheduledSmartNotifications() {
        try {
            log.info("Processing scheduled smart notifications");

            // Get active users (from WebSocket service or analytics)
            List<String> activeUsers = getActiveUsersForRecommendations();

            for (String userId : activeUsers) {
                // Check if it's time for recommendations
                if (shouldSendBookRecommendations(userId)) {
                    generatePersonalizedBookRecommendations(userId);
                }

                if (shouldSendMovieRecommendations(userId)) {
                    generatePersonalizedMovieRecommendations(userId);
                }

                // Check for reading/viewing reminders
                generateReadingReminderNotifications(userId);
                generateViewingReminderNotifications(userId);

                // Generate predictive notifications
                generatePredictiveNotifications(userId);
            }

        } catch (Exception e) {
            log.error("Error processing scheduled smart notifications", e);
        }
    }

    @Scheduled(cron = "0 0 9,13,19 * * ?") // 9 AM, 1 PM, 7 PM
    public void processTimeBasedSmartNotifications() {
        try {
            log.info("Processing time-based smart notifications");

            List<String> activeUsers = getActiveUsersForRecommendations();
            LocalDateTime now = LocalDateTime.now();
            int hour = now.getHour();

            // Morning recommendations (9 AM)
            if (hour == 9) {
                activeUsers.forEach(this::generatePersonalizedBookRecommendations);
            }

            // Afternoon recommendations (1 PM)
            if (hour == 13) {
                activeUsers.forEach(this::generatePersonalizedMovieRecommendations);
            }

            // Evening reminders (7 PM)
            if (hour == 19) {
                activeUsers.parallelStream().forEach(userId -> {
                    generateReadingReminderNotifications(userId);
                    generateViewingReminderNotifications(userId);
                });
            }

        } catch (Exception e) {
            log.error("Error processing time-based smart notifications", e);
        }
    }

    // ================= HELPER METHODS =================

    private void createRecommendationNotifications(String userId, List<Map<String, Object>> recommendations, String contentType) {
        for (Map<String, Object> recommendation : recommendations) {
            String title = (String) recommendation.get("title");
            String description = (String) recommendation.get("description");
            Double relevanceScore = (Double) recommendation.get("relevanceScore");

            NotificationType notificationType = "BOOK".equals(contentType) ?
                NotificationType.RECOMMENDATION_BOOK : NotificationType.RECOMMENDATION_MOVIE;

            String icon = getRecommendationIcon(relevanceScore);
            String personalizedMessage = generatePersonalizedMessage(userId, title, contentType, relevanceScore);

            Notification recommendationNotif = Notification.builder()
                    .userId(userId)
                    .type(notificationType)
                    .title(icon + " Đề xuất cho bạn!")
                    .message(personalizedMessage)
                    .metadata(Map.of(
                            "contentType", contentType.toLowerCase(),
                            "recommendationId", recommendation.get("id"),
                            "title", title,
                            "description", description,
                            "relevanceScore", relevanceScore,
                            "actionUrl", getRecommendationActionUrl(recommendation, contentType),
                            "imageUrl", recommendation.get("imageUrl")
                    ))
                    .build();

            notificationService.createAndSendNotification(recommendationNotif);
        }
    }

    private Notification createPredictiveNotification(String userId, Map<String, Object> prediction) {
        try {
            String predictionType = (String) prediction.get("type");
            Map<String, Object> data = (Map<String, Object>) prediction.get("data");

            switch (predictionType) {
                case "likely_to_read":
                    return Notification.builder()
                            .userId(userId)
                            .type(NotificationType.RECOMMENDATION_BOOK)
                            .title("📚 Sách bạn có thể thích")
                            .message(String.format("Dựa trên lịch sử, bạn có thể thích '%s'", data.get("title")))
                            .metadata(Map.of(
                                    "contentType", "book",
                                    "bookId", data.get("id"),
                                    "predictionType", predictionType,
                                    "confidence", prediction.get("confidence"),
                                    "actionUrl", String.format("/books/%s", data.get("id"))
                            ))
                            .build();

                case "likely_to_watch":
                    return Notification.builder()
                            .userId(userId)
                            .type(NotificationType.RECOMMENDATION_MOVIE)
                            .title("🎬 Phim bạn có thể thích")
                            .message(String.format("Dựa trên lịch sử, bạn có thể thích '%s'", data.get("title")))
                            .metadata(Map.of(
                                    "contentType", "movie",
                                    "movieId", data.get("id"),
                                    "predictionType", predictionType,
                                    "confidence", prediction.get("confidence"),
                                    "actionUrl", String.format("/movies/%s", data.get("id"))
                            ))
                            .build();

                case "continue_reading":
                    return Notification.builder()
                            .userId(userId)
                            .type(NotificationType.READING_REMINDER)
                            .title("📚 Đọc tiếp nhé!")
                            .message(String.format("Bạn đã dừng đọc '%s' tại chapter %d. Tiếp tục đọc nhé!",
                                    data.get("title"), data.get("currentChapter")))
                            .metadata(Map.of(
                                    "contentType", "book",
                                    "bookId", data.get("id"),
                                    "currentChapterId", data.get("currentChapterId"),
                                    "predictionType", predictionType,
                                    "confidence", prediction.get("confidence"),
                                    "actionUrl", String.format("/books/%s/chapters/%s", data.get("id"), data.get("nextChapterId"))
                            ))
                            .build();

                case "continue_watching":
                    return Notification.builder()
                            .userId(userId)
                            .type(NotificationType.VIEWING_REMINDER)
                            .title("🎬 Xem tiếp nhé!")
                            .message(String.format("Bạn đã dừng xem '%s' tại %d. Tiếp tục xem nhé!",
                                    data.get("title"), data.get("currentTime")))
                            .metadata(Map.of(
                                    "contentType", "movie",
                                    "movieId", data.get("id"),
                                    "currentTime", data.get("currentTime"),
                                    "predictionType", predictionType,
                                    "confidence", prediction.get("confidence"),
                                    "actionUrl", String.format("/movies/%s?t=%d", data.get("id"), data.get("currentTime")))
                            ))
                            .build();

                default:
                    log.warn("Unknown prediction type: {}", predictionType);
                    return null;
            }

        } catch (Exception e) {
            log.error("Error creating predictive notification", e);
            return null;
        }
    }

    private String getRecommendationIcon(Double relevanceScore) {
        if (relevanceScore >= 0.9) return "🔥";
        if (relevanceScore >= 0.8) return "⭐";
        if (relevanceScore >= 0.7) return "👍";
        if (relevanceScore >= 0.6) return "📚";
        if (relevanceScore >= 0.5) return "🎬";
        return "💡";
    }

    private String generatePersonalizedMessage(String userId, String title, String contentType, Double relevanceScore) {
        Map<String, Object> userProfile = userService.getUserProfile(userId);
        String userName = (String) userProfile.get("username");

        String relevance = getRelevanceDescription(relevanceScore);
        String contentTypeName = "BOOK".equals(contentType) ? "sách" : "phim";

        if (userName != null) {
            return String.format("%s %s, đây là %s %s rất hợp với bạn! %s",
                    userName, title, relevance, contentTypeName, getActionSuggestion(contentType));
        } else {
            return String.format("Đây là %s %s rất hợp với bạn! %s %s",
                    contentTypeName, title, relevance, getActionSuggestion(contentType));
        }
    }

    private String getRelevanceDescription(Double score) {
        if (score >= 0.9) return "rất phù hợp";
        if (score >= 0.8) return "phù hợp";
        if (score >= 0.7) return "khá phù hợp";
        if (score >= 0.6) return "có thể phù hợp";
        return "đề xuất";
    }

    private String getActionSuggestion(String contentType) {
        return "BOOK".equals(contentType) ?
                "Hãy thử đọc ngay nhé!" : "Hãy thử xem ngay nhé!";
    }

    private String getRecommendationActionUrl(Map<String, Object> recommendation, String contentType) {
        String id = (String) recommendation.get("id");
        return "BOOK".equals(contentType) ?
                "/books/" + id : "/movies/" + id;
    }

    private boolean shouldSendReadingReminder(Double avgReadingTime, LocalDateTime lastReadingSession) {
        // Send reminder if user hasn't read for 2 days and their average reading time suggests they're active
        return lastReadingSession == null ||
               lastReadingSession.isBefore(LocalDateTime.now().minusDays(2)) &&
               avgReadingTime != null && avgReadingTime > 30; // minutes
    }

    private boolean shouldSendViewingReminder(Double avgViewingTime, LocalDateTime lastViewingSession) {
        // Send reminder if user hasn't watched for 3 days and their average viewing time suggests they're active
        return lastViewingSession == null ||
               lastViewingSession.isBefore(LocalDateTime.now().minusDays(3)) &&
               avgViewingTime != null && avgViewingTime > 45; // minutes
    }

    private List<Map<String, Object>> getCurrentReadingBooks(String userId) {
        // This would integrate with reading-progress-service
        // For demo, return mock data
        return Collections.emptyList();
    }

    private List<Map<String, Object>> getCurrentWatchingMovies(String userId) {
        // This would integrate with viewing-progress-service
        // For demo, return mock data
        return Collections.emptyList();
    }

    private List<String> getActiveUsersForRecommendations() {
        // This would get active users from WebSocket service or analytics
        // For demo, return empty list
        return Collections.emptyList();
    }

    private boolean shouldSendBookRecommendations(String userId) {
        LocalDateTime lastSent = lastRecommendationTime.get(userId + ":books");
        return lastSent == null || lastSent.isBefore(LocalDateTime.now().minusHours(6));
    }

    private boolean shouldSendMovieRecommendations(String userId) {
        LocalDateTime lastSent = lastRecommendationTime.get(userId + ":movies");
        return lastSent == null || lastSent.isBefore(LocalDateTime.now().minusHours(6));
    }

    private Map<String, Object> analyzeUserPatterns(String userId) {
        // Analyze user's reading/viewing patterns, time preferences, genre preferences, etc.
        // This would integrate with analytics service
        return Map.of(
                "preferredReadingTime", "evening",
                "preferredViewingTime", "night",
                "mostActiveDay", "weekend",
                "averageSessionLength", 45,
                "completionRate", 0.75
        );
    }

    private List<Map<String, Object>> generatePredictions(Map<String, Object> userPatterns) {
        List<Map<String, Object>> predictions = new ArrayList<>();

        // Predict based on patterns
        predictions.add(Map.of(
                "type", "likely_to_read",
                "confidence", 0.85,
                "data", Map.of(
                        "title", "The Great Adventure",
                        "id", "book123",
                        "reason", "Similar to books you've enjoyed"
                )
        ));

        return predictions;
    }
}