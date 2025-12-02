package com.dathihi.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class UserService {

    private final RestTemplate restTemplate;

    public UserService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Get users who have preference for specific book genre
     */
    public List<String> getUsersByBookPreference(String genre) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/users/by-book-preference?genre=" + genre;

            // Mock implementation for now
            return Arrays.asList("user1", "user2", "user3"); // Mock users

        } catch (Exception e) {
            log.error("Error getting users by book preference for genre: {}", genre, e);
            return Arrays.asList();
        }
    }

    /**
     * Get users who have preference for specific movie genre
     */
    public List<String> getUsersByMoviePreference(String genre) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/users/by-movie-preference?genre=" + genre;

            // Mock implementation for now
            return Arrays.asList("user4", "user5", "user6"); // Mock users

        } catch (Exception e) {
            log.error("Error getting users by movie preference for genre: {}", genre, e);
            return Arrays.asList();
        }
    }

    /**
     * Get users who are following a specific book
     */
    public List<String> getBookFollowers(Long bookId) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/books/" + bookId + "/followers";

            // Mock implementation for now
            return Arrays.asList("user1", "user2"); // Mock followers

        } catch (Exception e) {
            log.error("Error getting book followers for bookId: {}", bookId, e);
            return Arrays.asList();
        }
    }

    /**
     * Get users who are following a specific movie
     */
    public List<String> getMovieFollowers(Long movieId) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/movies/" + movieId + "/followers";

            // Mock implementation for now
            return Arrays.asList("user3", "user4"); // Mock followers

        } catch (Exception e) {
            log.error("Error getting movie followers for movieId: {}", movieId, e);
            return Arrays.asList();
        }
    }

    /**
     * Get users who are interested in a movie (marked as want to watch)
     */
    public List<String> getUsersInterestedInMovie(Long movieId) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/movies/" + movieId + "/interested";

            // Mock implementation for now
            return Arrays.asList("user5", "user6"); // Mock interested users

        } catch (Exception e) {
            log.error("Error getting users interested in movie for movieId: {}", movieId, e);
            return Arrays.asList();
        }
    }

    /**
     * Get participants in a chat conversation
     */
    public List<String> getConversationParticipants(String conversationId) {
        try {
            // In a real implementation, this would call chat-service
            String url = "http://chat-service/conversations/" + conversationId + "/participants";

            // Mock implementation for now
            return Arrays.asList("user1", "user2", "user3"); // Mock participants

        } catch (Exception e) {
            log.error("Error getting conversation participants for conversationId: {}", conversationId, e);
            return Arrays.asList();
        }
    }

    /**
     * Get user profile information
     */
    public Map<String, Object> getUserProfile(String userId) {
        try {
            // In a real implementation, this would call profile-service
            String url = "http://profile-service/users/" + userId;

            // Mock implementation for now
            return Map.of(
                "id", userId,
                "username", "user" + userId,
                "email", "user" + userId + "@example.com",
                "preferences", Map.of(
                    "bookGenres", Arrays.asList("Fiction", "Fantasy"),
                    "movieGenres", Arrays.asList("Action", "Drama")
                )
            );

        } catch (Exception e) {
            log.error("Error getting user profile for userId: {}", userId, e);
            return Map.of();
        }
    }
}