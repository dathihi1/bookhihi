package com.dathihi.video.service;

import com.dathihi.video.entity.Video;
import com.dathihi.video.entity.VideoStatus;
import com.dathihi.video.entity.VideoType;
import com.dathihi.video.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingService {

    private final VideoRepository videoRepository;
    private final VideoStorageService storageService;
    private final VideoMetadataService metadataService;
    private final VideoEventPublisher eventPublisher;
    private final VideoConfigService configService;

    /**
     * Process uploaded video file
     */
    @Async("videoProcessingExecutor")
    @Transactional
    public CompletableFuture<Video> processUploadedVideo(MultipartFile file, String userId, Map<String, Object> metadata) {
        log.info("Starting video processing for user: {}, file: {}", userId, file.getOriginalFilename());

        try {
            // Create video entity
            Video video = Video.builder()
                    .title((String) metadata.get("title"))
                    .description((String) metadata.get("description"))
                    .userId(userId)
                    .originalFilename(file.getOriginalFilename())
                    .fileFormat(getFileExtension(file.getOriginalFilename()))
                    .mimeType(file.getContentType())
                    .fileSize(file.getSize())
                    .status(VideoStatus.PENDING)
                    .videoType(VideoType.valueOf((String) metadata.getOrDefault("videoType", VideoType.MOVIE.name())))
                    .build();

            // Save initial video record
            video = videoRepository.save(video);

            // Store original file
            String originalFilePath = storageService.storeOriginalFile(file, video.getId());
            video.setFilePath(originalFilePath);

            // Update status
            video.markAsProcessing();
            videoRepository.save(video);

            // Start processing pipeline
            return processVideoPipeline(video);

        } catch (Exception e) {
            log.error("Error processing video upload", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Main video processing pipeline
     */
    private CompletableFuture<Video> processVideoPipeline(Video video) {
        log.info("Starting video processing pipeline for video: {}", video.getId());

        try {
            // Step 1: Extract metadata
            extractVideoMetadata(video);

            // Step 2: Generate thumbnails
            generateThumbnails(video);

            // Step 3: Generate preview
            generatePreview(video);

            // Step 4: Transcode to different qualities
            transcodeVideo(video);

            // Step 5: Create HLS streams
            createHLSStreams(video);

            // Step 6: Create DASH streams
            createDASHStreams(video);

            // Step 7: Generate subtitles if needed
            generateSubtitles(video);

            // Step 8: Apply DRM if required
            if (video.getIsPremium()) {
                applyDRM(video);
            }

            // Step 9: Update analytics
            updateVideoAnalytics(video);

            // Step 10: Mark as completed
            video.markAsCompleted();
            video = videoRepository.save(video);

            // Publish completion event
            eventPublisher.publishVideoProcessingCompleted(video);

            log.info("Video processing completed successfully for video: {}", video.getId());
            return CompletableFuture.completedFuture(video);

        } catch (Exception e) {
            log.error("Error in video processing pipeline for video: {}", video.getId(), e);
            video.markAsFailed(e.getMessage());
            videoRepository.save(video);
            eventPublisher.publishVideoProcessingFailed(video, e.getMessage());
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Extract video metadata
     */
    private void extractVideoMetadata(Video video) throws IOException {
        log.info("Extracting metadata for video: {}", video.getId());

        String filePath = video.getFilePath();
        Path videoPath = Paths.get(filePath);

        if (!Files.exists(videoPath)) {
            throw new IOException("Video file not found: " + filePath);
        }

        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(filePath)) {
            grabber.start();

            // Extract basic metadata
            video.setDuration((long) grabber.getLengthInTime() / 1000000); // Convert to seconds
            video.setWidth(grabber.getImageWidth());
            video.setHeight(grabber.getImageHeight());
            video.setFrameRate(java.math.BigDecimal.valueOf(grabber.getVideoFrameRate()));
            video.setBitRate((long) grabber.getVideoBitrate());
            video.setCodec(grabber.getVideoCodecName());
            video.setAudioCodec(grabber.getAudioCodecName());
            video.setSampleRate(grabber.getSampleRate());
            video.setAudioBitrate(grabber.getAudioBitrate());

            // Calculate aspect ratio
            if (video.getWidth() > 0 && video.getHeight() > 0) {
                double gcd = java.math.BigInteger.valueOf(video.getWidth())
                        .gcd(java.math.BigInteger.valueOf(video.getHeight()))
                        .doubleValue();
                int widthRatio = (int) (video.getWidth() / gcd);
                int heightRatio = (int) (video.getHeight() / gcd);
                video.setAspectRatio(widthRatio + ":" + heightRatio);
            }

            // Format duration
            if (video.getDuration() != null) {
                long hours = video.getDuration() / 3600;
                long minutes = (video.getDuration() % 3600) / 60;
                long seconds = video.getDuration() % 60;
                if (hours > 0) {
                    video.setDurationFormatted(String.format("%02d:%02d:%02d", hours, minutes, seconds));
                } else {
                    video.setDurationFormatted(String.format("%02d:%02d", minutes, seconds));
                }
            }

            grabber.stop();
        }

        videoRepository.save(video);
        log.info("Metadata extraction completed for video: {}", video.getId());
    }

    /**
     * Generate thumbnails
     */
    private void generateThumbnails(Video video) throws IOException {
        log.info("Generating thumbnails for video: {}", video.getId());

        String filePath = video.getFilePath();
        int thumbnailCount = configService.getThumbnailCount();
        int thumbnailWidth = configService.getThumbnailWidth();

        Map<String, String> thumbnailUrls = new HashMap<>();

        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(filePath)) {
            grabber.start();

            long totalFrames = grabber.getLengthInFrames();
            long frameInterval = totalFrames / (thumbnailCount + 1);

            for (int i = 1; i <= thumbnailCount; i++) {
                long frameNumber = frameInterval * i;
                grabber.setVideoFrameNumber(frameNumber);

                var frame = grabber.grab();
                if (frame != null) {
                    String thumbnailPath = generateThumbnailImage(frame, video.getId(), i, thumbnailWidth);
                    String thumbnailUrl = storageService.storeThumbnail(thumbnailPath, video.getId(), i);
                    thumbnailUrls.put("thumb_" + i, thumbnailUrl);

                    // Set first thumbnail as primary
                    if (i == 1) {
                        video.setThumbnailUrl(thumbnailUrl);
                    }

                    // Clean up temp file
                    Files.deleteIfExists(Paths.get(thumbnailPath));
                }
            }

            grabber.stop();
        }

        // Store all thumbnail URLs in metadata
        video.setMetadataJson(com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(thumbnailUrls));
        videoRepository.save(video);

        log.info("Generated {} thumbnails for video: {}", thumbnailCount, video.getId());
    }

    /**
     * Generate preview clip
     */
    private void generatePreview(Video video) throws IOException {
        log.info("Generating preview for video: {}", video.getId());

        String filePath = video.getFilePath();
        long previewDuration = configService.getPreviewDuration();
        long videoDuration = video.getDuration();

        if (videoDuration <= previewDuration) {
            log.info("Video too short for preview generation: {}", video.getId());
            return;
        }

        // Generate preview from first 30 seconds
        String previewPath = generateVideoPreview(filePath, video.getId(), previewDuration);
        String previewUrl = storageService.storePreview(previewPath, video.getId());
        video.setPreviewUrl(previewUrl);

        // Clean up temp file
        Files.deleteIfExists(Paths.get(previewPath));

        videoRepository.save(video);
        log.info("Preview generation completed for video: {}", video.getId());
    }

    /**
     * Transcode video to different qualities
     */
    private void transcodeVideo(Video video) throws IOException {
        log.info("Transcoding video: {}", video.getId());

        String filePath = video.getFilePath();
        var profiles = configService.getTranscodingProfiles();
        Map<String, String> qualityUrls = new HashMap<>();

        for (var profile : profiles) {
            log.info("Transcoding to quality: {} for video: {}", profile.getName(), video.getId());

            String transcodedPath = transcodeToQuality(filePath, video.getId(), profile);
            String transcodedUrl = storageService.storeTranscodedVideo(transcodedPath, video.getId(), profile.getName());
            qualityUrls.put(profile.getName(), transcodedUrl);

            // Clean up temp file
            Files.deleteIfExists(Paths.get(transcodedPath));
        }

        video.setQualityUrls(qualityUrls);
        videoRepository.save(video);

        log.info("Transcoding completed for video: {}", video.getId());
    }

    /**
     * Create HLS streams
     */
    private void createHLSStreams(Video video) throws IOException {
        log.info("Creating HLS streams for video: {}", video.getId());

        var qualityUrls = video.getQualityUrls();
        if (qualityUrls == null || qualityUrls.isEmpty()) {
            throw new IOException("No transcoded videos available for HLS creation");
        }

        String hlsPath = createHLSManifest(qualityUrls, video.getId());
        String hlsUrl = storageService.storeHLSStream(hlsPath, video.getId());
        video.setHlsUrl(hlsUrl);

        // Clean up temp file
        Files.deleteIfExists(Paths.get(hlsPath));

        videoRepository.save(video);
        log.info("HLS streams created for video: {}", video.getId());
    }

    /**
     * Create DASH streams
     */
    private void createDASHStreams(Video video) throws IOException {
        log.info("Creating DASH streams for video: {}", video.getId());

        var qualityUrls = video.getQualityUrls();
        if (qualityUrls == null || qualityUrls.isEmpty()) {
            throw new IOException("No transcoded videos available for DASH creation");
        }

        String dashPath = createDASHManifest(qualityUrls, video.getId());
        String dashUrl = storageService.storeDASHStream(dashPath, video.getId());
        video.setDashUrl(dashUrl);

        // Clean up temp file
        Files.deleteIfExists(Paths.get(dashPath));

        videoRepository.save(video);
        log.info("DASH streams created for video: {}", video.getId());
    }

    /**
     * Generate subtitles
     */
    private void generateSubtitles(Video video) {
        log.info("Generating subtitles for video: {}", video.getId());

        // This would integrate with speech-to-text services
        // For now, we'll just log the operation
        if (configService.isSubtitleGenerationEnabled()) {
            // TODO: Integrate with speech-to-text service
            log.info("Subtitle generation would be implemented here for video: {}", video.getId());
        }
    }

    /**
     * Apply DRM to premium content
     */
    private void applyDRM(Video video) throws IOException {
        log.info("Applying DRM to video: {}", video.getId());

        if (!video.getIsPremium()) {
            return;
        }

        // Generate encryption key
        String encryptionKeyId = generateEncryptionKey(video.getId());
        video.setEncryptionKeyId(encryptionKeyId);
        video.setDrmEnabled(true);

        // Store encryption key securely (this would integrate with AWS KMS or similar)
        storageService.storeEncryptionKey(encryptionKeyId, video.getId());

        // Apply encryption to transcoded videos
        var qualityUrls = video.getQualityUrls();
        if (qualityUrls != null) {
            Map<String, String> encryptedUrls = new HashMap<>();
            for (Map.Entry<String, String> entry : qualityUrls.entrySet()) {
                String encryptedPath = encryptVideoFile(entry.getValue(), video.getId(), encryptionKeyId);
                String encryptedUrl = storageService.storeEncryptedVideo(encryptedPath, video.getId(), entry.getKey());
                encryptedUrls.put(entry.getKey(), encryptedUrl);

                // Clean up temp file
                Files.deleteIfExists(Paths.get(encryptedPath));
            }
            video.setQualityUrls(encryptedUrls);
        }

        videoRepository.save(video);
        log.info("DRM applied to video: {}", video.getId());
    }

    /**
     * Update video analytics
     */
    private void updateVideoAnalytics(Video video) {
        log.info("Updating analytics for video: {}", video.getId());

        // Calculate engagement score
        video.updateEngagementScore();

        // Calculate relevance score based on metadata
        // This would integrate with machine learning models
        video.setRelevanceScore(calculateRelevanceScore(video));

        videoRepository.save(video);
    }

    // Helper methods
    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }

    private String generateThumbnailImage(var frame, Long videoId, int index, int width) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        String thumbnailPath = tempDir + "/thumbnail_" + videoId + "_" + index + ".jpg";

        try (FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(thumbnailPath, width, -1)) {
            recorder.setVideoCodecName("libx264");
            recorder.setFormat("image2");
            recorder.setPixelFormat(org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_YUVJ420P);
            recorder.record(frame, org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_YUVJ420P);
        }

        return thumbnailPath;
    }

    private String generateVideoPreview(String inputPath, Long videoId, long duration) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        String previewPath = tempDir + "/preview_" + videoId + ".mp4";

        // Use FFmpeg to create preview
        ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg",
                "-i", inputPath,
                "-t", String.valueOf(duration),
                "-c:v", "libx264",
                "-preset", "medium",
                "-crf", "23",
                "-c:a", "aac",
                "-b:a", "128k",
                "-y",
                previewPath
        );
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("FFmpeg preview generation failed with exit code: " + exitCode);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Preview generation interrupted", e);
        }

        return previewPath;
    }

    private String transcodeToQuality(String inputPath, Long videoId, var profile) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        String outputPath = tempDir + "/transcoded_" + videoId + "_" + profile.getName() + ".mp4";

        ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg",
                "-i", inputPath,
                "-c:v", profile.getCodec(),
                "-s", profile.getWidth() + "x" + profile.getHeight(),
                "-b:v", profile.getBitrate() + "k",
                "-c:a", "aac",
                "-b:a", profile.getAudioBitrate() + "k",
                "-preset", "medium",
                "-crf", "23",
                "-y",
                outputPath
        );
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("FFmpeg transcoding failed with exit code: " + exitCode);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Video transcoding interrupted", e);
        }

        return outputPath;
    }

    private String createHLSManifest(Map<String, String> qualityUrls, Long videoId) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        String manifestPath = tempDir + "/manifest_" + videoId + ".m3u8";

        StringBuilder manifest = new StringBuilder();
        manifest.append("#EXTM3U\n");
        manifest.append("#EXT-X-VERSION:3\n");
        manifest.append("#EXT-X-MEDIA-SEQUENCE:0\n");
        manifest.append("#EXT-X-PLAYLIST-TYPE:VOD\n");

        // Add quality variants
        int bandwidth = 1000000; // Start with 1 Mbps
        for (String quality : qualityUrls.keySet()) {
            manifest.append("#EXT-X-STREAM-INF:BANDWIDTH=")
                   .append(bandwidth)
                   .append(",RESOLUTION=");

            // Add dimensions based on quality
            if (quality.contains("720")) {
                manifest.append("1280x720");
                bandwidth = 2500000;
            } else if (quality.contains("480")) {
                manifest.append("854x480");
                bandwidth = 1500000;
            } else if (quality.contains("360")) {
                manifest.append("640x360");
                bandwidth = 800000;
            } else if (quality.contains("1080")) {
                manifest.append("1920x1080");
                bandwidth = 5000000;
            }

            manifest.append("\n");
            manifest.append(qualityUrls.get(quality)).append("\n");
        }

        Files.write(Paths.get(manifestPath), manifest.toString().getBytes());
        return manifestPath;
    }

    private String createDASHManifest(Map<String, String> qualityUrls, Long videoId) throws IOException {
        String tempDir = System.getProperty("java.io.tmpdir");
        String manifestPath = tempDir + "/dash_" + videoId + ".mpd";

        // Create basic DASH manifest (simplified)
        StringBuilder manifest = new StringBuilder();
        manifest.append("<?xml version=\"1.0\"?>\n");
        manifest.append("<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" type=\"static\">\n");
        manifest.append("  <Period>\n");

        for (Map.Entry<String, String> entry : qualityUrls.entrySet()) {
            manifest.append("    <AdaptationSet mimeType=\"video/mp4\">\n");
            manifest.append("      <Representation id=\"")
                   .append(entry.getKey())
                   .append("\" bandwidth=\"1000000\">\n");
            manifest.append("        <BaseURL>")
                   .append(entry.getValue())
                   .append("</BaseURL>\n");
            manifest.append("      </Representation>\n");
            manifest.append("    </AdaptationSet>\n");
        }

        manifest.append("  </Period>\n");
        manifest.append("</MPD>");

        Files.write(Paths.get(manifestPath), manifest.toString().getBytes());
        return manifestPath;
    }

    private String generateEncryptionKey(Long videoId) {
        return "enc_key_" + videoId + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String encryptVideoFile(String inputPath, Long videoId, String encryptionKeyId) {
        // This would implement actual video encryption
        // For now, just return the input path as a placeholder
        return inputPath.replace(".mp4", "_encrypted.mp4");
    }

    private java.math.BigDecimal calculateRelevanceScore(Video video) {
        // Simple relevance score calculation
        // In production, this would use ML models
        double score = 0.5; // Base score

        if (video.getViews() != null) {
            score += Math.log10(Math.max(1, video.getViews())) * 0.1;
        }

        if (video.getAverageRating() != null) {
            score += video.getAverageRating().doubleValue() * 0.2;
        }

        if (video.getIsFeatured()) {
            score += 0.3;
        }

        return java.math.BigDecimal.valueOf(Math.min(1.0, score));
    }
}