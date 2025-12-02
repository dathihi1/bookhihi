package com.dathihi.video.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "videos",
       indexes = {
           @Index(name = "idx_video_user_id", columnList = "userId"),
           @Index(name = "idx_video_status", columnList = "status"),
           @Index(name = "idx_video_category_id", columnList = "categoryId"),
           @Index(name = "idx_video_published_at", columnList = "publishedAt"),
           @Index(name = "idx_video_views", columnList = "views"),
           @Index(name = "idx_video_created_at", columnList = "createdAt")
       })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "tags", columnDefinition = "TEXT")
    private String tags;  // Comma-separated tags

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VideoStatus status = VideoStatus.UPLOADING;

    @Column(name = "video_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private VideoType videoType = VideoType.MOVIE;

    @Column(name = "original_filename", length = 500)
    private String originalFilename;

    @Column(name = "file_path", length = 1000)
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_format", length = 20)
    private String fileFormat;

    @Column(name = "mime_type", length = 100)
    private String mimeType;

    @Column(name = "duration")  // Duration in seconds
    private Long duration;

    @Column(name = "duration_formatted", length = 20)
    private String durationFormatted;

    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;

    @Column(name = "aspect_ratio", length = 20)
    private String aspectRatio;

    @Column(name = "frame_rate", precision = 8, scale = 2)
    private BigDecimal frameRate;

    @Column(name = "bit_rate")
    private Long bitRate;

    @Column(name = "codec", length = 50)
    private String codec;

    @Column(name = "audio_codec", length = 50)
    private String audioCodec;

    @Column(name = "sample_rate")
    private Integer sampleRate;

    @Column(name = "audio_bitrate")
    private Integer audioBitrate;

    @Column(name = "thumbnail_url", length = 1000)
    private String thumbnailUrl;

    @Column(name = "preview_url", length = 1000)
    private String previewUrl;

    @Column(name = "hls_url", length = 1000)
    private String hlsUrl;

    @Column(name = "dash_url", length = 1000)
    private String dashUrl;

    @Column(name = "mp4_url", length = 1000)
    private String mp4Url;

    @ElementCollection
    @CollectionTable(name = "video_quality_profiles",
                    joinColumns = @JoinColumn(name = "video_id"))
    @MapKeyColumn(name = "profile_name", length = 50)
    @Column(name = "url", length = 1000)
    private Map<String, String> qualityUrls;

    @Column(name = "drm_enabled")
    private Boolean drmEnabled = false;

    @Column(name = "encryption_key_id", length = 100)
    private String encryptionKeyId;

    @Column(name = "is_public")
    private Boolean isPublic = false;

    @Column(name = "is_premium")
    private Boolean isPremium = false;

    @Column(name = "is_featured")
    private Boolean isFeatured = false;

    @Column(name = "age_rating", length = 10)
    private String ageRating;

    @Column(name = "language", length = 10)
    private String language;

    @Column(name = "available_languages", columnDefinition = "TEXT")
    private String availableLanguages;

    @Column(name = "subtitle_languages", columnDefinition = "TEXT")
    private String subtitleLanguages;

    @ElementCollection
    @CollectionTable(name = "video_subtitles",
                    joinColumns = @JoinColumn(name = "video_id"))
    @MapKeyColumn(name = "language", length = 10)
    @Column(name = "subtitle_url", length = 1000)
    private Map<String, String> subtitles;

    @Column(name = "views", nullable = false)
    private Long views = 0L;

    @Column(name = "unique_views")
    private Long uniqueViews = 0L;

    @Column(name = "likes")
    private Long likes = 0L;

    @Column(name = "dislikes")
    private Long dislikes = 0L;

    @Column(name = "shares")
    private Long shares = 0L;

    @Column(name = "downloads")
    private Long downloads = 0L;

    @Column(name = "average_rating", precision = 3, scale = 2)
    private BigDecimal averageRating;

    @Column(name = "total_ratings")
    private Long totalRatings = 0L;

    @Column(name = "watch_time", nullable = false)  // Total watch time in seconds
    private Long watchTime = 0L;

    @Column(name = "engagement_score", precision = 5, scale = 2)
    private BigDecimal engagementScore;

    @Column(name = "trending_score", precision = 10, scale = 2)
    private BigDecimal trendingScore;

    @Column(name = "relevance_score", precision = 5, scale = 2)
    private BigDecimal relevanceScore;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "scheduled_publish_at")
    private LocalDateTime scheduledPublishAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    @Column(name = "processing_completed_at")
    private LocalDateTime processingCompletedAt;

    @Column(name = "processing_error", columnDefinition = "TEXT")
    private String processingError;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (views == null) views = 0L;
        if (watchTime == null) watchTime = 0L;
        if (totalRatings == null) totalRatings = 0L;
        if (isPublic == null) isPublic = false;
        if (isPremium == null) isPremium = false;
        if (isFeatured == null) isFeatured = false;
        if (drmEnabled == null) drmEnabled = false;
        if (status == null) status = VideoStatus.UPLOADING;
        if (videoType == null) videoType = VideoType.MOVIE;
    }

    @PreUpdate
    protected void onUpdate() {
        // Update engagement score when views, likes, etc. change
        updateEngagementScore();

        // Update formatted duration
        if (duration != null && durationFormatted == null) {
            durationFormatted = formatDuration(duration);
        }
    }

    // Helper methods
    public boolean isPublished() {
        return status == VideoStatus.PUBLISHED &&
               publishedAt != null &&
               publishedAt.isBefore(LocalDateTime.now()) &&
               (expiresAt == null || expiresAt.isAfter(LocalDateTime.now()));
    }

    public boolean isProcessing() {
        return status == VideoStatus.PROCESSING || status == VideoStatus.TRANSCODING;
    }

    public boolean hasProcessingError() {
        return status == VideoStatus.FAILED && processingError != null;
    }

    public boolean isAvailableForStreaming() {
        return isPublished() && (hlsUrl != null || dashUrl != null || mp4Url != null);
    }

    public boolean isLiveStream() {
        return videoType == VideoType.LIVE_STREAM;
    }

    public String getPrimaryStreamingUrl() {
        if (hlsUrl != null) return hlsUrl;
        if (dashUrl != null) return dashUrl;
        return mp4Url;
    }

    public boolean hasQuality(String quality) {
        return qualityUrls != null && qualityUrls.containsKey(quality);
    }

    public String getQualityUrl(String quality) {
        return qualityUrls != null ? qualityUrls.get(quality) : null;
    }

    public boolean hasSubtitle(String language) {
        return subtitles != null && subtitles.containsKey(language);
    }

    public String getSubtitleUrl(String language) {
        return subtitles != null ? subtitles.get(language) : null;
    }

    public void incrementViews() {
        this.views++;
        updateEngagementScore();
    }

    public void incrementUniqueViews() {
        this.uniqueViews++;
        updateEngagementScore();
    }

    public void incrementLikes() {
        this.likes++;
        updateEngagementScore();
    }

    public void addWatchTime(long seconds) {
        this.watchTime += seconds;
        updateEngagementScore();
    }

    public void updateRating(BigDecimal newRating) {
        if (newRating != null) {
            if (averageRating == null || totalRatings == 0) {
                averageRating = newRating;
            } else {
                // Weighted average
                BigDecimal totalScore = averageRating.multiply(BigDecimal.valueOf(totalRatings));
                totalScore = totalScore.add(newRating);
                this.totalRatings++;
                averageRating = totalScore.divide(BigDecimal.valueOf(totalRatings), 2, BigDecimal.ROUND_HALF_UP);
            }
        }
    }

    public void markAsPublished() {
        this.status = VideoStatus.PUBLISHED;
        this.publishedAt = LocalDateTime.now();
    }

    public void markAsProcessing() {
        this.status = VideoStatus.PROCESSING;
        this.processingStartedAt = LocalDateTime.now();
    }

    public void markAsTranscoding() {
        this.status = VideoStatus.TRANSCODING;
    }

    public void markAsCompleted() {
        this.status = VideoStatus.COMPLETED;
        this.processingCompletedAt = LocalDateTime.now();
        if (publishedAt == null) {
            markAsPublished();
        }
    }

    public void markAsFailed(String error) {
        this.status = VideoStatus.FAILED;
        this.processingError = error;
    }

    public void markAsArchived() {
        this.status = VideoStatus.ARCHIVED;
    }

    private void updateEngagementScore() {
        // Calculate engagement score based on views, likes, watch time, etc.
        double score = 0.0;

        if (views > 0) {
            score += Math.log10(views) * 0.4;
        }
        if (uniqueViews > 0) {
            double uniqueRatio = (double) uniqueViews / views;
            score += uniqueRatio * 0.3;
        }
        if (likes > 0 && views > 0) {
            double likeRatio = (double) likes / views;
            score += likeRatio * 0.2;
        }
        if (watchTime > 0 && duration > 0) {
            double completionRate = Math.min(1.0, (double) watchTime / duration / views);
            score += completionRate * 0.1;
        }

        this.engagementScore = BigDecimal.valueOf(score);
    }

    private String formatDuration(Long seconds) {
        if (seconds == null || seconds <= 0) return "00:00";

        Duration duration = Duration.ofSeconds(seconds);
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        long secs = duration.toSecondsPart();

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, secs);
        } else {
            return String.format("%02d:%02d", minutes, secs);
        }
    }

    public boolean isVideo() {
        return videoType == VideoType.MOVIE || videoType == VideoType.SERIES_EPISODE || videoType == VideoType.DOCUMENTARY;
    }

    public boolean isSeriesContent() {
        return videoType == VideoType.SERIES_EPISODE || videoType == VideoType.SERIES_TRAILER;
    }

    public boolean isDownloadable() {
        return isPublished() && mp4Url != null && !drmEnabled;
    }

    public boolean requiresSubscription() {
        return isPremium && !isFreeContent();
    }

    public boolean isFreeContent() {
        return !isPremium || "FREE".equalsIgnoreCase(ageRating);
    }
}