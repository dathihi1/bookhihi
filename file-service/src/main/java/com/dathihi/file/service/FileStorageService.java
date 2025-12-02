package com.dathihi.file.service;

import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final MinioClient minioClient;

    @Value("${minio.endpoint}")
    private String minioEndpoint;

    @Value("${minio.buckets.covers}")
    private String coversBucket;

    @Value("${minio.buckets.avatars}")
    private String avatarsBucket;

    @Value("${minio.buckets.chapters}")
    private String chaptersBucket;

    /**
     * Upload book cover image with automatic resizing
     */
    public String uploadCoverImage(MultipartFile file, Long bookId) {
        try {
            validateImage(file);
            
            String extension = getFileExtension(file.getOriginalFilename());
            String fileName = "book-" + bookId + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
            
            // Resize image to standard cover size (300x450 for book covers)
            byte[] resizedImage = resizeImage(file.getInputStream(), 300, 450, extension);
            
            // Upload to MinIO
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(coversBucket)
                    .object(fileName)
                    .stream(new ByteArrayInputStream(resizedImage), resizedImage.length, -1)
                    .contentType(file.getContentType())
                    .build());
            
            log.info("Uploaded cover image: {}", fileName);
            return getPublicUrl(coversBucket, fileName);
            
        } catch (Exception e) {
            log.error("Error uploading cover image", e);
            throw new RuntimeException("Failed to upload cover image: " + e.getMessage());
        }
    }

    /**
     * Upload user avatar with automatic resizing
     */
    public String uploadAvatar(MultipartFile file, String userId) {
        try {
            validateImage(file);
            
            String extension = getFileExtension(file.getOriginalFilename());
            String fileName = "avatar-" + userId + "-" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
            
            // Resize to square avatar (200x200)
            byte[] resizedImage = resizeImage(file.getInputStream(), 200, 200, extension);
            
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(avatarsBucket)
                    .object(fileName)
                    .stream(new ByteArrayInputStream(resizedImage), resizedImage.length, -1)
                    .contentType(file.getContentType())
                    .build());
            
            log.info("Uploaded avatar: {}", fileName);
            return getPublicUrl(avatarsBucket, fileName);
            
        } catch (Exception e) {
            log.error("Error uploading avatar", e);
            throw new RuntimeException("Failed to upload avatar: " + e.getMessage());
        }
    }

    /**
     * Upload chapter image (for images embedded in chapters)
     */
    public String uploadChapterImage(MultipartFile file, Long bookId, Integer chapterNumber) {
        try {
            validateImage(file);
            
            String extension = getFileExtension(file.getOriginalFilename());
            String fileName = "book-" + bookId + "/chapter-" + chapterNumber + "/" 
                    + UUID.randomUUID().toString().substring(0, 8) + "." + extension;
            
            // Resize to max width 800px, maintain aspect ratio
            byte[] resizedImage = resizeImageMaxWidth(file.getInputStream(), 800, extension);
            
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(chaptersBucket)
                    .object(fileName)
                    .stream(new ByteArrayInputStream(resizedImage), resizedImage.length, -1)
                    .contentType(file.getContentType())
                    .build());
            
            log.info("Uploaded chapter image: {}", fileName);
            return getPublicUrl(chaptersBucket, fileName);
            
        } catch (Exception e) {
            log.error("Error uploading chapter image", e);
            throw new RuntimeException("Failed to upload chapter image: " + e.getMessage());
        }
    }

    /**
     * Delete a file from storage
     */
    public void deleteFile(String bucket, String fileName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(fileName)
                    .build());
            log.info("Deleted file: {}/{}", bucket, fileName);
        } catch (Exception e) {
            log.error("Error deleting file", e);
            throw new RuntimeException("Failed to delete file: " + e.getMessage());
        }
    }

    /**
     * Get a pre-signed URL for temporary access (for private files)
     */
    public String getPresignedUrl(String bucket, String fileName, int expiryMinutes) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(fileName)
                    .expiry(expiryMinutes, TimeUnit.MINUTES)
                    .build());
        } catch (Exception e) {
            log.error("Error getting presigned URL", e);
            throw new RuntimeException("Failed to get presigned URL: " + e.getMessage());
        }
    }

    /**
     * Get public URL for a file
     */
    public String getPublicUrl(String bucket, String fileName) {
        return minioEndpoint + "/" + bucket + "/" + fileName;
    }

    private void validateImage(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("File must be an image");
        }
        
        // Max 10MB
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("File size must be less than 10MB");
        }
    }

    private byte[] resizeImage(InputStream input, int width, int height, String extension) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thumbnails.of(input)
                .size(width, height)
                .outputFormat(extension)
                .toOutputStream(output);
        return output.toByteArray();
    }

    private byte[] resizeImageMaxWidth(InputStream input, int maxWidth, String extension) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Thumbnails.of(input)
                .width(maxWidth)
                .outputFormat(extension)
                .toOutputStream(output);
        return output.toByteArray();
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "jpg";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }
}

