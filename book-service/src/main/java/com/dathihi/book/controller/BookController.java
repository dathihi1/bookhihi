package com.dathihi.book.controller;

import com.dathihi.book.dto.*;
import com.dathihi.book.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<BookResponse>>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {
        
        PageResponse<BookResponse> result = bookService.getAllBooks(page, size, sort, genre, status, search);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> getBookById(@PathVariable Long id) {
        BookResponse result = bookService.getBookById(id);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookResponse>> createBook(@Valid @RequestBody BookRequest request) {
        BookResponse result = bookService.createBook(request);
        return ResponseEntity.ok(ApiResponse.success(result, "Book created successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookRequest request) {
        BookResponse result = bookService.updateBook(id, request);
        return ResponseEntity.ok(ApiResponse.success(result, "Book updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Book deleted successfully"));
    }

    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<BookResponse>>> getFeaturedBooks() {
        List<BookResponse> result = bookService.getFeaturedBooks();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/ranking")
    public ResponseEntity<ApiResponse<PageResponse<BookResponse>>> getRanking(
            @RequestParam(defaultValue = "views") String type,
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(defaultValue = "20") int size) {
        
        PageResponse<BookResponse> result = bookService.getRanking(type, period, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/view")
    public ResponseEntity<ApiResponse<BookResponse>> incrementViewCount(@PathVariable Long id) {
        BookResponse result = bookService.incrementViewCount(id);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/rate")
    public ResponseEntity<ApiResponse<BookResponse>> rateBook(
            @PathVariable Long id,
            @RequestBody Map<String, Double> body) {
        Double rating = body.get("rating");
        if (rating == null || rating < 1 || rating > 5) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(1001, "Rating must be between 1 and 5"));
        }
        BookResponse result = bookService.rateBook(id, rating);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}/chapter-count")
    public ResponseEntity<ApiResponse<BookResponse>> updateChapterCount(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> body) {
        Integer count = body.get("count");
        BookResponse result = bookService.updateChapterCount(id, count);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/genres")
    public ResponseEntity<ApiResponse<List<String>>> getAllGenres() {
        List<String> result = bookService.getAllGenres();
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}

