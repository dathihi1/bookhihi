package com.dathihi.search.controller;

import com.dathihi.search.document.BookDocument;
import com.dathihi.search.dto.ApiResponse;
import com.dathihi.search.dto.BookSearchRequest;
import com.dathihi.search.dto.SearchResponse;
import com.dathihi.search.dto.SuggestionResponse;
import com.dathihi.search.service.BookSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
@Slf4j
public class SearchController {

    private final BookSearchService bookSearchService;

    /**
     * Simple text search
     * GET /search/books?q=keyword&page=0&size=20
     */
    @GetMapping
    public ApiResponse<SearchResponse<BookDocument>> search(
            @RequestParam(name = "q", required = false, defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Search request: q={}, page={}, size={}", query, page, size);
        
        SearchResponse<BookDocument> results;
        if (query.isBlank()) {
            results = bookSearchService.advancedSearch(BookSearchRequest.builder()
                    .page(page)
                    .size(size)
                    .build());
        } else {
            results = bookSearchService.search(query, page, size);
        }
        
        return ApiResponse.<SearchResponse<BookDocument>>builder()
                .message("Search completed")
                .result(results)
                .build();
    }

    /**
     * Advanced search with filters
     * POST /search/books/advanced
     */
    @PostMapping("/advanced")
    public ApiResponse<SearchResponse<BookDocument>> advancedSearch(
            @RequestBody BookSearchRequest request) {
        
        log.info("Advanced search request: {}", request);
        SearchResponse<BookDocument> results = bookSearchService.advancedSearch(request);
        
        return ApiResponse.<SearchResponse<BookDocument>>builder()
                .message("Search completed")
                .result(results)
                .build();
    }

    /**
     * Get featured books
     * GET /search/books/featured
     */
    @GetMapping("/featured")
    public ApiResponse<List<BookDocument>> getFeaturedBooks() {
        List<BookDocument> featured = bookSearchService.getFeaturedBooks();
        return ApiResponse.<List<BookDocument>>builder()
                .message("Featured books retrieved")
                .result(featured)
                .build();
    }

    /**
     * Get top rated books
     * GET /search/books/top-rated?minRating=4.0&page=0&size=10
     */
    @GetMapping("/top-rated")
    public ApiResponse<SearchResponse<BookDocument>> getTopRatedBooks(
            @RequestParam(defaultValue = "4.0") double minRating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        SearchResponse<BookDocument> results = bookSearchService.getTopRatedBooks(page, size, minRating);
        return ApiResponse.<SearchResponse<BookDocument>>builder()
                .message("Top rated books retrieved")
                .result(results)
                .build();
    }

    /**
     * Search by genres
     * GET /search/books/by-genres?genres=Fantasy,Action&page=0&size=20
     */
    @GetMapping("/by-genres")
    public ApiResponse<SearchResponse<BookDocument>> searchByGenres(
            @RequestParam List<String> genres,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        SearchResponse<BookDocument> results = bookSearchService.searchByGenres(genres, page, size);
        return ApiResponse.<SearchResponse<BookDocument>>builder()
                .message("Books by genres retrieved")
                .result(results)
                .build();
    }

    /**
     * Index a book (for internal use / admin)
     * POST /search/books/index
     */
    @PostMapping("/index")
    public ApiResponse<BookDocument> indexBook(@RequestBody BookDocument book) {
        BookDocument indexed = bookSearchService.indexBook(book);
        return ApiResponse.<BookDocument>builder()
                .message("Book indexed successfully")
                .result(indexed)
                .build();
    }

    /**
     * Bulk index books (for reindexing)
     * POST /search/books/reindex
     */
    @PostMapping("/reindex")
    public ApiResponse<String> reindexBooks(@RequestBody List<BookDocument> books) {
        bookSearchService.reindexAll(books);
        return ApiResponse.<String>builder()
                .message("Reindexing completed")
                .result(books.size() + " books indexed")
                .build();
    }

    /**
     * Delete a book from index
     * DELETE /search/books/{id}
     */
    @DeleteMapping("/{id}")
    public ApiResponse<String> deleteBook(@PathVariable String id) {
        bookSearchService.deleteBook(id);
        return ApiResponse.<String>builder()
                .message("Book deleted from index")
                .result(id)
                .build();
    }

    /**
     * Health check
     * GET /search/books/health
     */
    @GetMapping("/health")
    public ApiResponse<String> health() {
        return ApiResponse.<String>builder()
                .message("Search service is running")
                .result("OK")
                .build();
    }

    // ==================== SUGGESTION ENDPOINTS ====================

    /**
     * Get comprehensive suggestions
     * GET /search/books/suggestions?q={query}&size=10
     */
    @GetMapping("/suggestions")
    public ApiResponse<SuggestionResponse> getSuggestions(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "10") int size) {

        log.info("Getting suggestions for query: {}, size: {}", query, size);

        if (query == null || query.trim().length() < 2) {
            SuggestionResponse emptyResponse = SuggestionResponse.builder()
                    .query(query)
                    .totalCount(0)
                    .build();

            return ApiResponse.<SuggestionResponse>builder()
                    .message("Query too short for suggestions")
                    .result(emptyResponse)
                    .build();
        }

        SuggestionResponse suggestions = bookSearchService.getSuggestions(query.trim(), size);

        return ApiResponse.<SuggestionResponse>builder()
                .message("Suggestions retrieved")
                .result(suggestions)
                .build();
    }

    /**
     * Get title suggestions only
     * GET /search/books/suggestions/titles?q={query}&size=5
     */
    @GetMapping("/suggestions/titles")
    public ApiResponse<List<SuggestionResponse.SuggestionItem>> getTitleSuggestions(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "5") int size) {

        log.info("Getting title suggestions for query: {}, size: {}", query, size);

        if (query == null || query.trim().length() < 2) {
            return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                    .message("Query too short for suggestions")
                    .result(List.of())
                    .build();
        }

        List<SuggestionResponse.SuggestionItem> suggestions =
                bookSearchService.getTitleSuggestions(query.trim(), size);

        return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                .message("Title suggestions retrieved")
                .result(suggestions)
                .build();
    }

    /**
     * Get author suggestions only
     * GET /search/books/suggestions/authors?q={query}&size=5
     */
    @GetMapping("/suggestions/authors")
    public ApiResponse<List<SuggestionResponse.SuggestionItem>> getAuthorSuggestions(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "5") int size) {

        log.info("Getting author suggestions for query: {}, size: {}", query, size);

        if (query == null || query.trim().length() < 2) {
            return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                    .message("Query too short for suggestions")
                    .result(List.of())
                    .build();
        }

        List<SuggestionResponse.SuggestionItem> suggestions =
                bookSearchService.getAuthorSuggestions(query.trim(), size);

        return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                .message("Author suggestions retrieved")
                .result(suggestions)
                .build();
    }

    /**
     * Get genre suggestions only
     * GET /search/books/suggestions/genres?q={query}&size=5
     */
    @GetMapping("/suggestions/genres")
    public ApiResponse<List<SuggestionResponse.SuggestionItem>> getGenreSuggestions(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "5") int size) {

        log.info("Getting genre suggestions for query: {}, size: {}", query, size);

        if (query == null || query.trim().length() < 2) {
            return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                    .message("Query too short for suggestions")
                    .result(List.of())
                    .build();
        }

        List<SuggestionResponse.SuggestionItem> suggestions =
                bookSearchService.getGenreSuggestions(query.trim(), size);

        return ApiResponse.<List<SuggestionResponse.SuggestionItem>>builder()
                .message("Genre suggestions retrieved")
                .result(suggestions)
                .build();
    }
}

