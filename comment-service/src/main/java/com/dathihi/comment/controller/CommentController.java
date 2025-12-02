package com.dathihi.comment.controller;

import com.dathihi.comment.dto.request.CommentRequest;
import com.dathihi.comment.dto.request.CommentUpdateRequest;
import com.dathihi.comment.dto.response.ApiResponse;
import com.dathihi.comment.dto.response.CommentResponse;
import com.dathihi.comment.dto.response.CommentStatsResponse;
import com.dathihi.comment.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
@Slf4j
public class CommentController {

    private final CommentService commentService;

    /**
     * Create a new comment (authenticated)
     */
    @PostMapping
    public ApiResponse<CommentResponse> createComment(
            @RequestBody @Valid CommentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("REST: Create comment for book {} by user {}", request.getBookId(), userId);

        CommentResponse response = commentService.createComment(request, userId);

        return ApiResponse.<CommentResponse>builder()
                .message("Comment created successfully")
                .result(response)
                .build();
    }

    /**
     * Get comments by book ID (public)
     */
    @GetMapping("/book/{bookId}")
    public ApiResponse<Page<CommentResponse>> getCommentsByBook(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {
        log.info("REST: Get comments for book {}", bookId);

        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<CommentResponse> comments = commentService.getCommentsByBook(bookId, pageable);

        return ApiResponse.<Page<CommentResponse>>builder()
                .message("Comments retrieved successfully")
                .result(comments)
                .build();
    }

    /**
     * Get comments by chapter ID (public)
     */
    @GetMapping("/chapter/{chapterId}")
    public ApiResponse<Page<CommentResponse>> getCommentsByChapter(
            @PathVariable String chapterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {
        log.info("REST: Get comments for chapter {}", chapterId);

        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<CommentResponse> comments = commentService.getCommentsByChapter(chapterId, pageable);

        return ApiResponse.<Page<CommentResponse>>builder()
                .message("Comments retrieved successfully")
                .result(comments)
                .build();
    }

    /**
     * Get single comment by ID (public)
     */
    @GetMapping("/{id}")
    public ApiResponse<CommentResponse> getCommentById(@PathVariable String id) {
        log.info("REST: Get comment {}", id);

        CommentResponse comment = commentService.getCommentById(id);

        return ApiResponse.<CommentResponse>builder()
                .message("Comment retrieved successfully")
                .result(comment)
                .build();
    }

    /**
     * Get current user's comments (authenticated)
     */
    @GetMapping("/user/me")
    public ApiResponse<Page<CommentResponse>> getMyComments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = jwt.getSubject();
        log.info("REST: Get comments for user {}", userId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CommentResponse> comments = commentService.getMyComments(userId, pageable);

        return ApiResponse.<Page<CommentResponse>>builder()
                .message("Comments retrieved successfully")
                .result(comments)
                .build();
    }

    /**
     * Update comment (authenticated, owner only)
     */
    @PutMapping("/{id}")
    public ApiResponse<CommentResponse> updateComment(
            @PathVariable String id,
            @RequestBody @Valid CommentUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("REST: Update comment {} by user {}", id, userId);
        
        CommentResponse response = commentService.updateComment(id, request, userId);
        
        return ApiResponse.<CommentResponse>builder()
                .message("Comment updated successfully")
                .result(response)
                .build();
    }

    /**
     * Delete comment (authenticated, owner only)
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteComment(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("REST: Delete comment {} by user {}", id, userId);

        commentService.deleteComment(id, userId);

        return ApiResponse.<Void>builder()
                .message("Comment deleted successfully")
                .build();
    }

    /**
     * Like a comment (public)
     */
    @PostMapping("/{id}/like")
    public ApiResponse<CommentResponse> likeComment(@PathVariable String id) {
        log.info("REST: Like comment {}", id);

        CommentResponse response = commentService.likeComment(id);

        return ApiResponse.<CommentResponse>builder()
                .message("Comment liked successfully")
                .result(response)
                .build();
    }

    /**
     * Get comment statistics for a book (public)
     */
    @GetMapping("/stats/book/{bookId}")
    public ApiResponse<CommentStatsResponse> getCommentStats(@PathVariable Long bookId) {
        log.info("REST: Get comment stats for book {}", bookId);

        CommentStatsResponse stats = commentService.getCommentStats(bookId);

        return ApiResponse.<CommentStatsResponse>builder()
                .message("Statistics retrieved successfully")
                .result(stats)
                .build();
    }
}
