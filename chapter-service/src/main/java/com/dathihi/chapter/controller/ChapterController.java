package com.dathihi.chapter.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import com.dathihi.chapter.dto.ApiResponse;
import com.dathihi.chapter.dto.ChapterSummary;
import com.dathihi.chapter.dto.request.ChapterRequest;
import com.dathihi.chapter.dto.request.ChapterUpdateRequest;
import com.dathihi.chapter.dto.response.ChapterResponse;
import com.dathihi.chapter.dto.response.PageResponse;
import com.dathihi.chapter.service.ChapterService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/chapters")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class ChapterController {

    ChapterService chapterService;

    @PostMapping
    public ApiResponse<ChapterResponse> createChapter(@RequestBody @Valid ChapterRequest request) {
        log.info(
                "REST request to create chapter: Book {} - Chapter {}",
                request.getBookId(),
                request.getChapterNumber());
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.createChapter(request))
                .build();
    }

    /**
     * Get paginated chapter list (without content for faster loading)
     * GET /chapters/book/{bookId}?page=0&size=50
     */
    @GetMapping("/book/{bookId}")
    public ApiResponse<PageResponse<ChapterSummary>> getChaptersByBookIdPaginated(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        log.info("REST request to get chapters for book: {} (page: {}, size: {})", bookId, page, size);
        return ApiResponse.<PageResponse<ChapterSummary>>builder()
                .result(chapterService.getChaptersByBookIdPaginated(bookId, page, size))
                .build();
    }

    /**
     * Get all chapters for a book (for backward compatibility)
     * GET /chapters/book/{bookId}/all
     */
    @GetMapping("/book/{bookId}/all")
    public ApiResponse<List<ChapterResponse>> getAllChaptersByBookId(@PathVariable Long bookId) {
        log.info("REST request to get all chapters for book: {}", bookId);
        return ApiResponse.<List<ChapterResponse>>builder()
                .result(chapterService.getChaptersByBookId(bookId))
                .build();
    }

    /**
     * Get chapter content by ID (cached)
     * GET /chapters/{id}
     */
    @GetMapping("/{id}")
    public ApiResponse<ChapterResponse> getChapterById(@PathVariable String id) {
        log.info("REST request to get chapter by id: {}", id);
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.getChapterById(id))
                .build();
    }

    /**
     * Get chapter by book and chapter number (cached)
     * GET /chapters/book/{bookId}/number/{chapterNumber}
     */
    @GetMapping("/book/{bookId}/number/{chapterNumber}")
    public ApiResponse<ChapterResponse> getChapterByBookAndNumber(
            @PathVariable Long bookId, @PathVariable Integer chapterNumber) {
        log.info("REST request to get book {} chapter {}", bookId, chapterNumber);
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.getChapterByBookAndNumber(bookId, chapterNumber))
                .build();
    }

    /**
     * Get chapters in a range (for batch preloading)
     * GET /chapters/book/{bookId}/range?from=1&to=10
     */
    @GetMapping("/book/{bookId}/range")
    public ApiResponse<List<ChapterResponse>> getChaptersInRange(
            @PathVariable Long bookId, @RequestParam int from, @RequestParam int to) {
        log.info("REST request to get chapters {}-{} for book {}", from, to, bookId);
        return ApiResponse.<List<ChapterResponse>>builder()
                .result(chapterService.getChaptersInRange(bookId, from, to))
                .build();
    }

    @PutMapping("/{id}")
    public ApiResponse<ChapterResponse> updateChapter(
            @PathVariable String id, @RequestBody @Valid ChapterUpdateRequest request) {
        log.info("REST request to update chapter: {}", id);
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.updateChapter(id, request))
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteChapter(@PathVariable String id) {
        log.info("REST request to delete chapter: {}", id);
        chapterService.deleteChapter(id);
        return ApiResponse.<Void>builder()
                .message("Chapter deleted successfully")
                .build();
    }

    @GetMapping("/{id}/next")
    public ApiResponse<ChapterResponse> getNextChapter(@PathVariable String id) {
        log.info("REST request to get next chapter after: {}", id);
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.getNextChapter(id))
                .build();
    }

    @GetMapping("/{id}/previous")
    public ApiResponse<ChapterResponse> getPreviousChapter(@PathVariable String id) {
        log.info("REST request to get previous chapter before: {}", id);
        return ApiResponse.<ChapterResponse>builder()
                .result(chapterService.getPreviousChapter(id))
                .build();
    }

    @GetMapping("/book/{bookId}/count")
    public ApiResponse<Long> getChapterCount(@PathVariable Long bookId) {
        log.info("REST request to count chapters for book: {}", bookId);
        return ApiResponse.<Long>builder()
                .result(chapterService.getChapterCountByBookId(bookId))
                .build();
    }
}
