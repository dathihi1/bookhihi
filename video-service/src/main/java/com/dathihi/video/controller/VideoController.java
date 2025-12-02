package com.dathihi.video.controller;

import com.dathihi.video.dto.*;
import com.dathihi.video.entity.Video;
import com.dathihi.video.entity.VideoStatus;
import com.dathihi.video.entity.VideoType;
import com.dathihi.video.service.VideoProcessingService;
import com.dathihi.video.service.VideoSearchService;
import com.dathihi.video.service.VideoStreamingService;
import com.dathihi.video.service.VideoAnalyticsService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/api/v1/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoProcessingService processingService;
    private final VideoSearchService searchService;
    private final VideoStreamingService streamingService;
    private final VideoAnalyticsService analyticsService;
    private final VideoManagementService managementService;

    /**
     * Upload video
     */
    @PostMapping("/upload")
    @RateLimiter(name = "upload", fallbackMethod = "uploadFallback")
    public CompletableFuture<ResponseEntity<VideoUploadResponse>> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam("metadata") String metadata,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        log.info("Video upload request from user: {}, file: {}", userDetails.getUsername(), file.getOriginalFilename());

        try {
            // Parse metadata
            VideoMetadataRequest metadataRequest = VideoMetadataRequest.fromJson(metadata);

            // Validate file
            validateVideoFile(file);

            // Process upload
            CompletableFuture<Video> processingFuture = processingService.processUploadedVideo(
                    file, userDetails.getUsername(), metadataRequest.toMap());

            return processingFuture.thenApply(video -> ResponseEntity.ok(
                    VideoUploadResponse.builder()
                            .videoId(video.getId())
                            .status(video.getStatus())
                            .message("Video uploaded successfully and processing started")
                            .processingProgress(0)
                            .estimatedProcessingTime("10-30 minutes")
                            .build()
            ));

        } catch (Exception e) {
            log.error("Error processing video upload", e);
            return CompletableFuture.completedFuture(
                    ResponseEntity.badRequest().body(
                            VideoUploadResponse.builder()
                                    .error("Upload failed: " + e.getMessage())
                                    .build()
                    )
            );
        }
    }

    /**
     * Get streaming URL
     */
    @GetMapping("/{videoId}/stream")
    @RateLimiter(name = "streaming")
    @CircuitBreaker(name = "streaming", fallbackMethod = "streamingFallback")
    public ResponseEntity<VideoStreamingService.StreamingResponse> getStreamingUrl(
            @PathVariable Long videoId,
            @RequestParam(required = false) String quality,
            @RequestHeader("User-Agent") String userAgent,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            VideoStreamingService.StreamingResponse response = streamingService.getStreamingUrl(
                    videoId, userDetails.getUsername(), quality, userAgent);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error getting streaming URL for video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get HLS manifest
     */
    @GetMapping("/{videoId}/manifest/hls")
    @RateLimiter(name = "streaming")
    public ResponseEntity<String> getHLSManifest(
            @PathVariable Long videoId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            String manifestUrl = streamingService.getVideoManifest(videoId, userDetails.getUsername(), "hls");
            return ResponseEntity.ok(manifestUrl);

        } catch (Exception e) {
            log.error("Error getting HLS manifest for video: {}", videoId, e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get DASH manifest
     */
    @GetMapping("/{videoId}/manifest/dash")
    @RateLimiter(name = "streaming")
    public ResponseEntity<String> getDASHManifest(
            @PathVariable Long videoId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            String manifestUrl = streamingService.getVideoManifest(videoId, userDetails.getUsername(), "dash");
            return ResponseEntity.ok(manifestUrl);

        } catch (Exception e) {
            log.error("Error getting DASH manifest for video: {}", videoId, e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get quality-specific stream
     */
    @GetMapping("/{videoId}/stream/{quality}")
    @RateLimiter(name = "streaming")
    public ResponseEntity<String> getQualityStream(
            @PathVariable Long videoId,
            @PathVariable String quality,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            String streamUrl = streamingService.getQualityStreamUrl(videoId, userDetails.getUsername(), quality);
            return ResponseEntity.ok(streamUrl);

        } catch (Exception e) {
            log.error("Error getting quality stream for video: {}, quality: {}", videoId, quality, e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get download URL
     */
    @GetMapping("/{videoId}/download")
    @RateLimiter(name = "download")
    public ResponseEntity<String> getDownloadUrl(
            @PathVariable Long videoId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            String downloadUrl = streamingService.getDownloadUrl(videoId, userDetails.getUsername());
            return ResponseEntity.ok(downloadUrl);

        } catch (Exception e) {
            log.error("Error getting download URL for video: {}", videoId, e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get video details
     */
    @GetMapping("/{videoId}")
    @RateLimiter(name = "metadata")
    @CircuitBreaker(name = "metadata", fallbackMethod = "metadataFallback")
    public ResponseEntity<VideoDetailsResponse> getVideoDetails(
            @PathVariable Long videoId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            VideoDetailsResponse response = managementService.getVideoDetails(videoId, userDetails.getUsername());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error getting video details for: {}", videoId, e);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Update watch position
     */
    @PostMapping("/{videoId}/watch-position")
    @RateLimiter(name = "watch-position")
    public ResponseEntity<Void> updateWatchPosition(
            @PathVariable Long videoId,
            @RequestBody WatchPositionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            streamingService.updateWatchPosition(
                    videoId, userDetails.getUsername(), request.getPosition(), request.getTotalDuration());
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("Error updating watch position for video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get watch position
     */
    @GetMapping("/{videoId}/watch-position")
    @RateLimiter(name = "watch-position")
    public ResponseEntity<VideoStreamingService.WatchPosition> getWatchPosition(
            @PathVariable Long videoId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            VideoStreamingService.WatchPosition position = streamingService.getWatchPosition(
                    videoId, userDetails.getUsername());
            return ResponseEntity.ok(position);

        } catch (Exception e) {
            log.error("Error getting watch position for video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Search videos
     */
    @GetMapping("/search")
    @RateLimiter(name = "search")
    @CircuitBreaker(name = "search", fallbackMethod = "searchFallback")
    public ResponseEntity<Page<VideoSearchResponse>> searchVideos(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "relevance") String sort,
            @RequestParam(required = false) VideoType videoType,
            @RequestParam(required = false) Long categoryId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(getSortDirection(sort)), getSortField(sort)));
            Page<VideoSearchResponse> results = searchService.searchVideos(q, userDetails.getUsername(), videoType, categoryId, pageable);
            return ResponseEntity.ok(results);

        } catch (Exception e) {
            log.error("Error searching videos: {}", q, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get video recommendations
     */
    @GetMapping("/{videoId}/recommendations")
    @RateLimiter(name = "recommendations")
    @CircuitBreaker(name = "recommendations")
    public ResponseEntity<List<VideoSearchResponse>> getRecommendations(
            @PathVariable Long videoId,
            @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            List<VideoSearchResponse> recommendations = searchService.getRecommendations(videoId, userDetails.getUsername(), limit);
            return ResponseEntity.ok(recommendations);

        } catch (Exception e) {
            log.error("Error getting recommendations for video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get trending videos
     */
    @GetMapping("/trending")
    @RateLimiter(name = "trending")
    @CircuitBreaker(name = "trending")
    public ResponseEntity<Page<VideoSearchResponse>> getTrendingVideos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) VideoType videoType,
            @RequestParam(required = false) String timeWindow,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "trendingScore"));
            Page<VideoSearchResponse> results = searchService.getTrendingVideos(userDetails.getUsername(), videoType, timeWindow, pageable);
            return ResponseEntity.ok(results);

        } catch (Exception e) {
            log.error("Error getting trending videos", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get popular videos
     */
    @GetMapping("/popular")
    @RateLimiter(name = "popular")
    @CircuitBreaker(name = "popular")
    public ResponseEntity<Page<VideoSearchResponse>> getPopularVideos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) VideoType videoType,
            @RequestParam(required = false) Long categoryId,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "views"));
            Page<VideoSearchResponse> results = searchService.getPopularVideos(userDetails.getUsername(), videoType, categoryId, pageable);
            return ResponseEntity.ok(results);

        } catch (Exception e) {
            log.error("Error getting popular videos", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Rate video
     */
    @PostMapping("/{videoId}/rate")
    @RateLimiter(name = "rating")
    public ResponseEntity<Void> rateVideo(
            @PathVariable Long videoId,
            @RequestBody @Valid VideoRatingRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            analyticsService.rateVideo(videoId, userDetails.getUsername(), request.getRating(), request.getReview());
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("Error rating video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Like/dislike video
     */
    @PostMapping("/{videoId}/like")
    @RateLimiter(name = "like")
    public ResponseEntity<Void> likeVideo(
            @PathVariable Long videoId,
            @RequestBody LikeRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            analyticsService.likeVideo(videoId, userDetails.getUsername(), request.getLikeType());
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("Error liking video: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get user's watch history
     */
    @GetMapping("/history")
    @RateLimiter(name = "history")
    public ResponseEntity<Page<VideoSearchResponse>> getWatchHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "lastWatchedAt"));
            Page<VideoSearchResponse> history = analyticsService.getWatchHistory(userDetails.getUsername(), pageable);
            return ResponseEntity.ok(history);

        } catch (Exception e) {
            log.error("Error getting watch history", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get video analytics (admin only)
     */
    @GetMapping("/{videoId}/analytics")
    @RateLimiter(name = "analytics")
    public ResponseEntity<VideoAnalyticsResponse> getVideoAnalytics(
            @PathVariable Long videoId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            VideoAnalyticsResponse analytics = analyticsService.getVideoAnalytics(
                    videoId, userDetails.getUsername(), startDate, endDate);
            return ResponseEntity.ok(analytics);

        } catch (Exception e) {
            log.error("Error getting video analytics for: {}", videoId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    // Fallback methods for circuit breaker
    public ResponseEntity<VideoUploadResponse> uploadFallback(MultipartFile file, String metadata, UserDetails userDetails, Exception e) {
        log.warn("Upload service fallback triggered for user: {}", userDetails.getUsername());
        return ResponseEntity.status(503).body(
                VideoUploadResponse.builder()
                        .error("Upload service temporarily unavailable")
                        .build()
        );
    }

    public ResponseEntity<VideoStreamingService.StreamingResponse> streamingFallback(Long videoId, String quality, String userAgent, UserDetails userDetails, Exception e) {
        log.warn("Streaming service fallback triggered for video: {}", videoId);
        return ResponseEntity.status(503).build();
    }

    public ResponseEntity<VideoDetailsResponse> metadataFallback(Long videoId, UserDetails userDetails, Exception e) {
        log.warn("Metadata service fallback triggered for video: {}", videoId);
        return ResponseEntity.status(503).build();
    }

    public ResponseEntity<Page<VideoSearchResponse>> searchFallback(String q, int page, int size, String sort, VideoType videoType, Long categoryId, UserDetails userDetails, Exception e) {
        log.warn("Search service fallback triggered for query: {}", q);
        return ResponseEntity.status(503).build();
    }

    // Helper methods
    private void validateVideoFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("video/")) {
            throw new IllegalArgumentException("File must be a video file");
        }

        long maxSize = 5L * 1024 * 1024 * 1024; // 5GB
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 5GB");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.contains(".")) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        List<String> supportedFormats = List.of("mp4", "avi", "mov", "mkv", "wmv", "flv", "webm", "m4v");
        if (!supportedFormats.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file format: " + extension);
        }
    }

    private String getSortField(String sort) {
        switch (sort.toLowerCase()) {
            case "relevance":
                return "relevanceScore";
            case "views":
                return "views";
            case "date":
                return "publishedAt";
            case "rating":
                return "averageRating";
            case "duration":
                return "duration";
            default:
                return "relevanceScore";
        }
    }

    private String getSortDirection(String sort) {
        return sort.startsWith("-") ? "DESC" : "ASC";
    }
}