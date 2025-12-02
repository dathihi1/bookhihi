package com.dathihi.file.controller;

import com.dathihi.file.dto.ApiResponse;
import com.dathihi.file.dto.FileUploadResponse;
import com.dathihi.file.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileStorageService fileStorageService;

    /**
     * Upload book cover image
     * POST /file/files/covers/{bookId}
     */
    @PostMapping(value = "/covers/{bookId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileUploadResponse> uploadCover(
            @PathVariable Long bookId,
            @RequestParam("file") MultipartFile file) {
        
        log.info("Uploading cover for book {}", bookId);
        String url = fileStorageService.uploadCoverImage(file, bookId);
        
        return ApiResponse.<FileUploadResponse>builder()
                .message("Cover uploaded successfully")
                .result(FileUploadResponse.builder()
                        .url(url)
                        .fileName(file.getOriginalFilename())
                        .size(file.getSize())
                        .contentType(file.getContentType())
                        .build())
                .build();
    }

    /**
     * Upload user avatar
     * POST /file/files/avatars
     */
    @PostMapping(value = "/avatars", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileUploadResponse> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {
        
        String userId = jwt.getSubject();
        log.info("Uploading avatar for user {}", userId);
        String url = fileStorageService.uploadAvatar(file, userId);
        
        return ApiResponse.<FileUploadResponse>builder()
                .message("Avatar uploaded successfully")
                .result(FileUploadResponse.builder()
                        .url(url)
                        .fileName(file.getOriginalFilename())
                        .size(file.getSize())
                        .contentType(file.getContentType())
                        .build())
                .build();
    }

    /**
     * Upload chapter image
     * POST /file/files/chapters/{bookId}/{chapterNumber}
     */
    @PostMapping(value = "/chapters/{bookId}/{chapterNumber}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileUploadResponse> uploadChapterImage(
            @PathVariable Long bookId,
            @PathVariable Integer chapterNumber,
            @RequestParam("file") MultipartFile file) {
        
        log.info("Uploading image for book {} chapter {}", bookId, chapterNumber);
        String url = fileStorageService.uploadChapterImage(file, bookId, chapterNumber);
        
        return ApiResponse.<FileUploadResponse>builder()
                .message("Chapter image uploaded successfully")
                .result(FileUploadResponse.builder()
                        .url(url)
                        .fileName(file.getOriginalFilename())
                        .size(file.getSize())
                        .contentType(file.getContentType())
                        .build())
                .build();
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ApiResponse<String> health() {
        return ApiResponse.<String>builder()
                .message("File service is running")
                .result("OK")
                .build();
    }
}
