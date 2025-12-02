package com.dathihi.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationEngine {

    private final UserService userService;
    private final NotificationAnalyticsService analyticsService;

    // ================= COLLABORATIVE FILTERING =================

    public List<Map<String, Object>> getCollaborativeBookRecommendations(String userId, int limit) {
        try {
            log.debug("Getting collaborative book recommendations for user: {}", userId);

            // Mock implementation - in production, use user similarity algorithms
            List<Map<String, Object>> recommendations = new ArrayList<>();

            // Get similar users based on reading history
            List<String> similarUsers = getSimilarUsers(userId, 10);

            // Get books liked by similar users but not read by target user
            Set<String> userReadBooks = getUserReadBooks(userId);

            for (String similarUser : similarUsers) {
                List<Map<String, Object>> books = getUserFavoriteBooks(similarUser, 5);

                for (Map<String, Object> book : books) {
                    String bookId = (String) book.get("id");
                    if (!userReadBooks.contains(bookId)) {
                        Map<String, Object> recommendation = new HashMap<>(book);
                        recommendation.put("recommendationType", "collaborative");
                        recommendation.put("similarUsers", similarUser);
                        recommendation.put("relevanceScore", 0.7 + ThreadLocalRandom.current().nextDouble() * 0.2);
                        recommendation.put("reason", String.format("Người dùng tương tự %s cũng thích cuốn này", similarUser));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting collaborative book recommendations for user: {}", userId, e);
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> getCollaborativeMovieRecommendations(String userId, int limit) {
        try {
            log.debug("Getting collaborative movie recommendations for user: {}", userId);

            List<Map<String, Object>> recommendations = new ArrayList<>();
            List<String> similarUsers = getSimilarUsers(userId, 10);
            Set<String> userWatchedMovies = getUserWatchedMovies(userId);

            for (String similarUser : similarUsers) {
                List<Map<String, Object>> movies = getUserFavoriteMovies(similarUser, 5);

                for (Map<String, Object> movie : movies) {
                    String movieId = (String) movie.get("id");
                    if (!userWatchedMovies.contains(movieId)) {
                        Map<String, Object> recommendation = new HashMap<>(movie);
                        recommendation.put("recommendationType", "collaborative");
                        recommendation.put("similarUsers", similarUser);
                        recommendation.put("relevanceScore", 0.7 + ThreadLocalRandom.current().nextDouble() * 0.2);
                        recommendation.put("reason", String.format("Người dùng tương tự %s cũng thích bộ phim này", similarUser));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting collaborative movie recommendations for user: {}", userId, e);
            return Collections.emptyList();
        }
    }

    // ================= CONTENT-BASED FILTERING =================

    public List<Map<String, Object>> getContentBasedBookRecommendations(String userId, List<String> preferredGenres, int limit) {
        try {
            log.debug("Getting content-based book recommendations for user: {} with genres: {}", userId, preferredGenres);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (preferredGenres != null && !preferredGenres.isEmpty()) {
                // Get books in preferred genres with high ratings
                for (String genre : preferredGenres) {
                    List<Map<String, Object>> genreBooks = getBooksByGenre(genre, 10);

                    for (Map<String, Object> book : genreBooks) {
                        Map<String, Object> recommendation = new HashMap<>(book);
                        recommendation.put("recommendationType", "content_based");
                        recommendation.put("matchedGenre", genre);
                        recommendation.put("relevanceScore", 0.6 + ThreadLocalRandom.current().nextDouble() * 0.3);
                        recommendation.put("reason", String.format("Giống thể loại %s bạn thích", genre));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting content-based book recommendations for user: {}", userId, e);
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> getContentBasedMovieRecommendations(String userId, List<String> preferredGenres, int limit) {
        try {
            log.debug("Getting content-based movie recommendations for user: {} with genres: {}", userId, preferredGenres);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (preferredGenres != null && !preferredGenres.isEmpty()) {
                for (String genre : preferredGenres) {
                    List<Map<String, Object>> genreMovies = getMoviesByGenre(genre, 10);

                    for (Map<String, Object> movie : genreMovies) {
                        Map<String, Object> recommendation = new HashMap<>(movie);
                        recommendation.put("recommendationType", "content_based");
                        recommendation.put("matchedGenre", genre);
                        recommendation.put("relevanceScore", 0.6 + ThreadLocalRandom.current().nextDouble() * 0.3);
                        recommendation.put("reason", String.format("Giống thể loại %s bạn thích", genre));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting content-based movie recommendations for user: {}", userId, e);
            return Collections.emptyList();
        }
    }

    // ================= TRENDING RECOMMENDATIONS =================

    public List<Map<String, Object>> getTrendingBooksByGenres(List<String> genres, int limit) {
        try {
            log.debug("Getting trending books for genres: {}", genres);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (genres != null && !genres.isEmpty()) {
                for (String genre : genres) {
                    List<Map<String, Object>> trendingBooks = getTrendingBooksByGenre(genre, 3);

                    for (Map<String, Object> book : trendingBooks) {
                        Map<String, Object> recommendation = new HashMap<>(book);
                        recommendation.put("recommendationType", "trending");
                        recommendation.put("trendingGenre", genre);
                        recommendation.put("relevanceScore", 0.8 + ThreadLocalRandom.current().nextDouble() * 0.1);
                        recommendation.put("reason", String.format("Đang thịnh hành trong thể loại %s", genre));
                        recommendation.put("trendingScore", book.get("popularityScore"));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting trending books for genres: {}", genres, e);
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> getTrendingMoviesByGenres(List<String> genres, int limit) {
        try {
            log.debug("Getting trending movies for genres: {}", genres);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (genres != null && !genres.isEmpty()) {
                for (String genre : genres) {
                    List<Map<String, Object>> trendingMovies = getTrendingMoviesByGenre(genre, 3);

                    for (Map<String, Object> movie : trendingMovies) {
                        Map<String, Object> recommendation = new HashMap<>(movie);
                        recommendation.put("recommendationType", "trending");
                        recommendation.put("trendingGenre", genre);
                        recommendation.put("relevanceScore", 0.8 + ThreadLocalRandom.current().nextDouble() * 0.1);
                        recommendation.put("reason", String.format("Đang thịnh hành trong thể loại %s", genre));
                        recommendation.put("trendingScore", movie.get("popularityScore"));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting trending movies for genres: {}", genres, e);
            return Collections.emptyList();
        }
    }

    // ================= NEW RELEASES =================

    public List<Map<String, Object>> getNewBooksByAuthors(List<String> authors, int limit) {
        try {
            log.debug("Getting new books by authors: {}", authors);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (authors != null && !authors.isEmpty()) {
                for (String author : authors) {
                    List<Map<String, Object>> newBooks = getNewBooksByAuthor(author, 2);

                    for (Map<String, Object> book : newBooks) {
                        Map<String, Object> recommendation = new HashMap<>(book);
                        recommendation.put("recommendationType", "new_release");
                        recommendation.put("author", author);
                        recommendation.put("relevanceScore", 0.75 + ThreadLocalRandom.current().nextDouble() * 0.2);
                        recommendation.put("reason", String.format("Tác giả %s có sách mới", author));
                        recommendation.put("releaseDate", book.get("publishDate"));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting new books by authors: {}", authors, e);
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> getUpcomingMoviesByDirectors(List<String> directors, int limit) {
        try {
            log.debug("Getting upcoming movies by directors: {}", directors);

            List<Map<String, Object>> recommendations = new ArrayList<>();

            if (directors != null && !directors.isEmpty()) {
                for (String director : directors) {
                    List<Map<String, Object>> upcomingMovies = getUpcomingMoviesByDirector(director, 2);

                    for (Map<String, Object> movie : upcomingMovies) {
                        Map<String, Object> recommendation = new HashMap<>(movie);
                        recommendation.put("recommendationType", "upcoming_release");
                        recommendation.put("director", director);
                        recommendation.put("relevanceScore", 0.75 + ThreadLocalRandom.current().nextDouble() * 0.2);
                        recommendation.put("reason", String.format("Đạo diễn %s có phim mới sắp ra mắt", director));
                        recommendation.put("releaseDate", movie.get("premiereDate"));
                        recommendations.add(recommendation);
                    }
                }
            }

            return sortAndLimitRecommendations(recommendations, limit);

        } catch (Exception e) {
            log.error("Error getting upcoming movies by directors: {}", directors, e);
            return Collections.emptyList();
        }
    }

    // ================= HELPER METHODS =================

    private List<Map<String, Object>> sortAndLimitRecommendations(List<Map<String, Object>> recommendations, int limit) {
        return recommendations.stream()
                .sorted((a, b) -> Double.compare(
                        (Double) b.getOrDefault("relevanceScore", 0.0),
                        (Double) a.getOrDefault("relevanceScore", 0.0)))
                .limit(limit)
                .collect(Collectors.toList());
    }

    private List<String> getSimilarUsers(String userId, int count) {
        // Mock implementation - in production, use user similarity algorithms
        return Arrays.asList("user1", "user2", "user3", "user4", "user5")
                .subList(0, Math.min(count, 5));
    }

    private Set<String> getUserReadBooks(String userId) {
        // Mock implementation - in production, get from reading progress service
        return new HashSet<>(Arrays.asList("book1", "book2", "book3"));
    }

    private Set<String> getUserWatchedMovies(String userId) {
        // Mock implementation - in production, get from viewing progress service
        return new HashSet<>(Arrays.asList("movie1", "movie2", "movie3"));
    }

    private List<Map<String, Object>> getUserFavoriteBooks(String userId, int count) {
        // Mock implementation - in production, get from user ratings/reviews
        List<Map<String, Object>> books = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            books.add(Map.of(
                    "id", "book" + i,
                    "title", "Book " + i,
                    "author", "Author " + i,
                    "rating", 4.0 + ThreadLocalRandom.current().nextDouble(),
                    "imageUrl", "/api/books/book" + i + "/cover"
            ));
        }
        return books;
    }

    private List<Map<String, Object>> getUserFavoriteMovies(String userId, int count) {
        // Mock implementation
        List<Map<String, Object>> movies = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            movies.add(Map.of(
                    "id", "movie" + i,
                    "title", "Movie " + i,
                    "director", "Director " + i,
                    "rating", 4.0 + ThreadLocalRandom.current().nextDouble(),
                    "imageUrl", "/api/movies/movie" + i + "/poster",
                    "youtubeId", "youtube" + i
            ));
        }
        return movies;
    }

    private List<Map<String, Object>> getBooksByGenre(String genre, int count) {
        // Mock implementation
        List<Map<String, Object>> books = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            books.add(Map.of(
                    "id", "genre_book_" + i,
                    "title", genre + " Book " + i,
                    "author", genre + " Author " + i,
                    "genre", genre,
                    "rating", 4.0 + ThreadLocalRandom.current().nextDouble(),
                    "popularityScore", ThreadLocalRandom.current().nextDouble() * 100,
                    "imageUrl", "/api/books/genre_" + genre + "_book" + i + "/cover"
            ));
        }
        return books;
    }

    private List<Map<String, Object>> getMoviesByGenre(String genre, int count) {
        // Mock implementation
        List<Map<String, Object>> movies = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            movies.add(Map.of(
                    "id", "genre_movie_" + i,
                    "title", genre + " Movie " + i,
                    "director", genre + " Director " + i,
                    "genre", genre,
                    "rating", 4.0 + ThreadLocalRandom.current().nextDouble(),
                    "popularityScore", ThreadLocalRandom.current().nextDouble() * 100,
                    "imageUrl", "/api/movies/genre_" + genre + "_movie" + i + "/poster",
                    "youtubeId", "genre_youtube_" + i
            ));
        }
        return movies;
    }

    private List<Map<String, Object>> getTrendingBooksByGenre(String genre, int count) {
        // Mock implementation - in production, get from analytics
        List<Map<String, Object>> books = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            books.add(Map.of(
                    "id", "trending_" + genre + "_book_" + i,
                    "title", "Trending " + genre + " Book " + i,
                    "author", "Trending " + genre + " Author " + i,
                    "genre", genre,
                    "rating", 4.5 + ThreadLocalRandom.current().nextDouble(),
                    "popularityScore", 80 + ThreadLocalRandom.current().nextDouble() * 20,
                    "views", 10000 + ThreadLocalRandom.current().nextInt(50000),
                    "imageUrl", "/api/books/trending_" + genre + "_book" + i + "/cover"
            ));
        }
        return books;
    }

    private List<Map<String, Object>> getTrendingMoviesByGenre(String genre, int count) {
        // Mock implementation
        List<Map<String, Object>> movies = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            movies.add(Map.of(
                    "id", "trending_" + genre + "_movie_" + i,
                    "title", "Trending " + genre + " Movie " + i,
                    "director", "Trending " + genre + " Director " + i,
                    "genre", genre,
                    "rating", 4.5 + ThreadLocalRandom.current().nextDouble(),
                    "popularityScore", 80 + ThreadLocalRandom.current().nextDouble() * 20,
                    "views", 50000 + ThreadLocalRandom.current().nextInt(100000),
                    "imageUrl", "/api/movies/trending_" + genre + "_movie" + i + "/poster",
                    "youtubeId", "trending_" + genre + "_youtube_" + i
            ));
        }
        return movies;
    }

    private List<Map<String, Object>> getNewBooksByAuthor(String author, int count) {
        // Mock implementation
        List<Map<String, Object>> books = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            books.add(Map.of(
                    "id", "new_" + author + "_book_" + i,
                    "title", "New " + author + " Book " + i,
                    "author", author,
                    "publishDate", LocalDateTime.now().minusDays(ThreadLocalRandom.current().nextInt(30)).toString(),
                    "imageUrl", "/api/books/new_" + author + "_book" + i + "/cover"
            ));
        }
        return books;
    }

    private List<Map<String, Object>> getUpcomingMoviesByDirector(String director, int count) {
        // Mock implementation
        List<Map<String, Object>> movies = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            movies.add(Map.of(
                    "id", "upcoming_" + director + "_movie_" + i,
                    "title", "Upcoming " + director + " Movie " + i,
                    "director", director,
                    "premiereDate", LocalDateTime.now().plusDays(ThreadLocalRandom.current().nextInt(60)).toString(),
                    "imageUrl", "/api/movies/upcoming_" + director + "_movie" + i + "/poster",
                    "youtubeId", "upcoming_" + director + "_youtube_" + i
            ));
        }
        return movies;
    }
}