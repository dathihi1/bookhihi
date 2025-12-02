package com.dathihi.video.service;

import com.dathihi.video.entity.Video;
import com.dathihi.video.entity.VideoStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoStreamingService {

    private final VideoRepository videoRepository;
    private final VideoStorageService storageService;
    private final SubscriptionServiceClient subscriptionServiceClient;
    private final VideoAnalyticsService analyticsService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final VideoConfigService configService;

    /**
     * Get streaming URL for video
     */
    @Cacheable(value = "streaming-urls", key = "#videoId + ':' + #userId + ':' + #requestedQuality")
    public StreamingResponse getStreamingUrl(Long videoId, String userId, String requestedQuality, String userAgent) {
        log.info("Getting streaming URL for video: {}, user: {}, quality: {}", videoId, userId, requestedQuality);

        // Get video
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

        // Check if video is available for streaming
        if (!video.isAvailableForStreaming()) {
            throw new RuntimeException("Video not available for streaming: " + videoId);
        }

        // Check user permissions
        if (!hasAccessToVideo(video, userId)) {
            throw new RuntimeException("Access denied to video: " + videoId);
        }

        // Track view event
        trackViewEvent(video, userId, userAgent, requestedQuality);

        // Generate streaming URL based on available formats and user capabilities
        String streamingUrl = generateStreamingUrl(video, requestedQuality, userAgent);

        // Generate signed URL if CDN is enabled
        if (configService.isCdnEnabled()) {
            streamingUrl = generateSignedUrl(streamingUrl, userId, videoId);
        }

        // Determine best quality based on user capabilities
        String bestQuality = determineBestQuality(video, requestedQuality, userAgent);

        return StreamingResponse.builder()
                .videoId(videoId)
                .streamingUrl(streamingUrl)
                .hlsUrl(video.getHlsUrl())
                .dashUrl(video.getDashUrl())
                .mp4Url(video.getMp4Url())
                .availableQualities(video.getQualityUrls() != null ? video.getQualityUrls().keySet() : List.of())
                .bestQuality(bestQuality)
                .duration(video.getDuration())
                .durationFormatted(video.getDurationFormatted())
                .thumbnailUrl(video.getThumbnailUrl())
                .previewUrl(video.getPreviewUrl())
                .subtitles(video.getSubtitles())
                .drmEnabled(video.getDrmEnabled())
                .encryptionKeyId(video.getEncryptionKeyId())
                .isPremium(video.getIsPremium())
                .expiresAt(getUrlExpiryTime())
                .build();
    }

    /**
     * Get video manifest (HLS/DASH)
     */
    public String getVideoManifest(Long videoId, String userId, String manifestType) {
        log.info("Getting {} manifest for video: {}, user: {}", manifestType, videoId, userId);

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

        if (!hasAccessToVideo(video, userId)) {
            throw new RuntimeException("Access denied to video: " + videoId);
        }

        String manifestUrl;
        switch (manifestType.toLowerCase()) {
            case "hls":
                manifestUrl = video.getHlsUrl();
                break;
            case "dash":
                manifestUrl = video.getDashUrl();
                break;
            default:
                throw new RuntimeException("Unsupported manifest type: " + manifestType);
        }

        if (manifestUrl == null) {
            throw new RuntimeException("No manifest available for video: " + videoId);
        }

        // Generate signed manifest URL if needed
        if (configService.isSignedUrlsEnabled()) {
            manifestUrl = generateSignedUrl(manifestUrl, userId, videoId);
        }

        return manifestUrl;
    }

    /**
     * Get specific quality stream URL
     */
    public String getQualityStreamUrl(Long videoId, String userId, String quality) {
        log.info("Getting quality stream for video: {}, user: {}, quality: {}", videoId, userId, quality);

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

        if (!hasAccessToVideo(video, userId)) {
            throw new RuntimeException("Access denied to video: " + videoId);
        }

        String qualityUrl = video.getQualityUrl(quality);
        if (qualityUrl == null) {
            throw new RuntimeException("Quality not available: " + quality);
        }

        // Generate signed URL if needed
        if (configService.isSignedUrlsEnabled()) {
            qualityUrl = generateSignedUrl(qualityUrl, userId, videoId);
        }

        return qualityUrl;
    }

    /**
     * Get download URL for offline viewing
     */
    public String getDownloadUrl(Long videoId, String userId) {
        log.info("Getting download URL for video: {}, user: {}", videoId, userId);

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

        // Check if video supports downloading
        if (!video.isDownloadable()) {
            throw new RuntimeException("Video not available for download: " + videoId);
        }

        if (!hasDownloadAccess(video, userId)) {
            throw new RuntimeException("Download access denied for video: " + videoId);
        }

        String downloadUrl = video.getMp4Url();
        if (downloadUrl == null) {
            throw new RuntimeException("No download URL available for video: " + videoId);
        }

        // Generate signed download URL with longer expiry
        String signedUrl = generateSignedUrl(downloadUrl, userId, videoId, TimeUnit.DAYS.toSeconds(7));

        // Track download event
        analyticsService.trackDownload(videoId, userId);

        return signedUrl;
    }

    /**
     * Get user's watch position
     */
    public WatchPosition getWatchPosition(Long videoId, String userId) {
        log.debug("Getting watch position for video: {}, user: {}", videoId, userId);

        String cacheKey = "watch_position:" + userId + ":" + videoId;
        WatchPosition position = (WatchPosition) redisTemplate.opsForValue().get(cacheKey);

        if (position == null) {
            // Load from database
            position = analyticsService.getWatchPositionFromDB(videoId, userId);
            if (position != null) {
                // Cache for 24 hours
                redisTemplate.opsForValue().set(cacheKey, position, 24, TimeUnit.HOURS);
            }
        }

        return position != null ? position : WatchPosition.builder()
                .videoId(videoId)
                .userId(userId)
                .position(0L)
                .watchPercentage(0.0)
                .build();
    }

    /**
     * Update user's watch position
     */
    public void updateWatchPosition(Long videoId, String userId, Long position, Long totalDuration) {
        log.debug("Updating watch position for video: {}, user: {}, position: {}", videoId, userId, position);

        WatchPosition watchPosition = WatchPosition.builder()
                .videoId(videoId)
                .userId(userId)
                .position(position)
                .totalDuration(totalDuration)
                .watchPercentage(totalDuration > 0 ? (double) position / totalDuration * 100 : 0.0)
                .lastWatchedAt(LocalDateTime.now())
                .build();

        // Update cache
        String cacheKey = "watch_position:" + userId + ":" + videoId;
        redisTemplate.opsForValue().set(cacheKey, watchPosition, 24, TimeUnit.HOURS);

        // Update database asynchronously
        analyticsService.updateWatchPositionAsync(watchPosition);

        // Track watch time
        analyticsService.trackWatchTime(videoId, userId, position);
    }

    /**
     * Check if user has access to video
     */
    private boolean hasAccessToVideo(Video video, String userId) {
        // Public videos are accessible to everyone
        if (video.getIsPublic() && video.isPublished()) {
            return true;
        }

        // Premium videos require subscription
        if (video.getIsPremium()) {
            try {
                return subscriptionServiceClient.hasActiveSubscription(userId);
            } catch (Exception e) {
                log.error("Error checking subscription for user: {}", userId, e);
                return false;
            }
        }

        // Unpublished videos are not accessible
        if (!video.isPublished()) {
            return false;
        }

        // Check age restrictions
        if (video.getAgeRating() != null && !isAgeAppropriate(video.getAgeRating(), userId)) {
            return false;
        }

        return true;
    }

    /**
     * Check if user has download access
     */
    private boolean hasDownloadAccess(Video video, String userId) {
        if (!hasAccessToVideo(video, userId)) {
            return false;
        }

        // Premium content requires active subscription
        if (video.getIsPremium()) {
            try {
                return subscriptionServiceClient.hasActiveSubscription(userId) &&
                       subscriptionService.hasFeatureAccess(userId, "offline_download");
            } catch (Exception e) {
                log.error("Error checking download access for user: {}", userId, e);
                return false;
            }
        }

        // DRM content cannot be downloaded
        if (video.getDrmEnabled()) {
            return false;
        }

        return true;
    }

    /**
     * Generate streaming URL based on capabilities
     */
    private String generateStreamingUrl(Video video, String requestedQuality, String userAgent) {
        // Prioritize HLS for better adaptive streaming
        if (video.getHlsUrl() != null && supportsHLS(userAgent)) {
            return video.getHlsUrl();
        }

        // Fallback to DASH
        if (video.getDashUrl() != null && supportsDASH(userAgent)) {
            return video.getDashUrl();
        }

        // Fallback to MP4
        return video.getMp4Url();
    }

    /**
     * Determine best quality based on user capabilities and preferences
     */
    private String determineBestQuality(Video video, String requestedQuality, String userAgent) {
        if (requestedQuality != null && video.hasQuality(requestedQuality)) {
            return requestedQuality;
        }

        // Auto-select based on device capabilities
        boolean isMobile = userAgent.toLowerCase().contains("mobile");
        boolean isTablet = userAgent.toLowerCase().contains("tablet") || userAgent.toLowerCase().contains("ipad");

        if (isMobile) {
            return video.hasQuality("480p") ? "480p" : video.hasQuality("360p") ? "360p" : "720p";
        } else if (isTablet) {
            return video.hasQuality("720p") ? "720p" : video.hasQuality("480p") ? "480p" : "1080p";
        } else {
            // Desktop
            return video.hasQuality("1080p") ? "1080p" : video.hasQuality("720p") ? "720p" : "480p";
        }
    }

    /**
     * Check if user agent supports HLS
     */
    private boolean supportsHLS(String userAgent) {
        String ua = userAgent.toLowerCase();
        return ua.contains("safari") || ua.contains("iphone") || ua.contains("ipad") ||
               ua.contains("android") || ua.contains("chrome") || ua.contains("firefox");
    }

    /**
     * Check if user agent supports DASH
     */
    private boolean supportsDASH(String userAgent) {
        String ua = userAgent.toLowerCase();
        return ua.contains("chrome") || ua.contains("firefox") || ua.contains("edge") ||
               ua.contains("safari") && ua.contains("mobile"); // Safari on iOS
    }

    /**
     * Generate signed URL for security
     */
    private String generateSignedUrl(String url, String userId, Long videoId) {
        return generateSignedUrl(url, userId, videoId, TimeUnit.HOURS.toSeconds(1));
    }

    private String generateSignedUrl(String url, String userId, Long videoId, long expirySeconds) {
        // This would integrate with AWS CloudFront or similar CDN
        // For now, return the URL with token parameters
        String token = UUID.randomUUID().toString().replace("-", "");
        long expiry = System.currentTimeMillis() / 1000 + expirySeconds;

        if (url.contains("?")) {
            return url + "&token=" + token + "&expires=" + expiry + "&user=" + userId;
        } else {
            return url + "?token=" + token + "&expires=" + expiry + "&user=" + userId;
        }
    }

    /**
     * Get URL expiry time
     */
    private LocalDateTime getUrlExpiryTime() {
        return LocalDateTime.now().plusHours(1);
    }

    /**
     * Check age appropriateness
     */
    private boolean isAgeAppropriate(String ageRating, String userId) {
        // This would integrate with user profile service to check user age
        // For now, assume all content is appropriate
        return true;
    }

    /**
     * Track view event
     */
    private void trackViewEvent(Video video, String userId, String userAgent, String quality) {
        analyticsService.trackViewAsync(video.getId(), userId, userAgent, quality);
    }

    // Inner classes for response objects
    @lombok.Data
    @lombok.Builder
    public static class StreamingResponse {
        private Long videoId;
        private String streamingUrl;
        private String hlsUrl;
        private String dashUrl;
        private String mp4Url;
        private List<String> availableQualities;
        private String bestQuality;
        private Long duration;
        private String durationFormatted;
        private String thumbnailUrl;
        private String previewUrl;
        private java.util.Map<String, String> subtitles;
        private Boolean drmEnabled;
        private String encryptionKeyId;
        private Boolean isPremium;
        private LocalDateTime expiresAt;
    }

    @lombok.Data
    @lombok.Builder
    public static class WatchPosition {
        private Long videoId;
        private String userId;
        private Long position;
        private Long totalDuration;
        private Double watchPercentage;
        private LocalDateTime lastWatchedAt;
        private Boolean completed;
    }
}