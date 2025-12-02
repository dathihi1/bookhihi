package com.dathihi.search.service;

import com.dathihi.search.document.BookDocument;
import com.dathihi.search.dto.BookSearchRequest;
import com.dathihi.search.dto.SearchResponse;
import com.dathihi.search.dto.SuggestionRequest;
import com.dathihi.search.dto.SuggestionResponse;
import com.dathihi.search.dto.SuggestionResponse.SuggestionItem;
import com.dathihi.search.repository.BookSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookSearchService {

    private final BookSearchRepository bookSearchRepository;

    /**
     * Full-text search across all fields
     */
    public SearchResponse<BookDocument> search(String query, int page, int size) {
        log.info("Searching for: {}", query);
        Pageable pageable = PageRequest.of(page, size);
        Page<BookDocument> results = bookSearchRepository.searchAll(query, pageable);
        return toSearchResponse(results);
    }

    /**
     * Advanced search with filters
     */
    public SearchResponse<BookDocument> advancedSearch(BookSearchRequest request) {
        log.info("Advanced search: {}", request);
        
        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                buildSort(request.getSortBy(), request.getSortDir())
        );

        Page<BookDocument> results;

        if (request.getQuery() != null && !request.getQuery().isBlank()) {
            results = bookSearchRepository.searchAll(request.getQuery(), pageable);
        } else if (request.getGenre() != null && !request.getGenre().isBlank()) {
            results = bookSearchRepository.findByGenresContaining(request.getGenre(), pageable);
        } else if (request.getStatus() != null && !request.getStatus().isBlank()) {
            results = bookSearchRepository.findByStatus(request.getStatus(), pageable);
        } else if (request.getAuthor() != null && !request.getAuthor().isBlank()) {
            results = bookSearchRepository.findByAuthorContaining(request.getAuthor(), pageable);
        } else {
            results = bookSearchRepository.findAll(pageable);
        }

        return toSearchResponse(results);
    }

    /**
     * Get featured books
     */
    public List<BookDocument> getFeaturedBooks() {
        return bookSearchRepository.findByFeaturedTrueOrderByViewCountDesc();
    }

    /**
     * Get top rated books
     */
    public SearchResponse<BookDocument> getTopRatedBooks(int page, int size, double minRating) {
        Pageable pageable = PageRequest.of(page, size);
        Page<BookDocument> results = bookSearchRepository.findByRatingGreaterThanOrderByRatingDesc(minRating, pageable);
        return toSearchResponse(results);
    }

    /**
     * Search by genres
     */
    public SearchResponse<BookDocument> searchByGenres(List<String> genres, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<BookDocument> results = bookSearchRepository.findByGenresIn(genres, pageable);
        return toSearchResponse(results);
    }

    /**
     * Index a book document
     */
    public BookDocument indexBook(BookDocument book) {
        log.info("Indexing book: {}", book.getId());
        return bookSearchRepository.save(book);
    }

    /**
     * Delete a book from index
     */
    public void deleteBook(String bookId) {
        log.info("Deleting book from index: {}", bookId);
        bookSearchRepository.deleteById(bookId);
    }

    /**
     * Reindex all books
     */
    public void reindexAll(List<BookDocument> books) {
        log.info("Reindexing {} books", books.size());
        bookSearchRepository.saveAll(books);
    }

    // ==================== SUGGESTION METHODS ====================

    /**
     * Get comprehensive suggestions based on query
     */
    public SuggestionResponse getSuggestions(String query, int size) {
        log.info("Getting suggestions for query: {}, size: {}", query, size);

        if (query == null || query.length() < 2) {
            return SuggestionResponse.builder()
                    .query(query)
                    .totalCount(0)
                    .build();
        }

        List<SuggestionItem> titleSuggestions = getTitleSuggestions(query, Math.max(5, size / 2));
        List<SuggestionItem> authorSuggestions = getAuthorSuggestions(query, Math.max(3, size / 3));
        List<SuggestionItem> genreSuggestions = getGenreSuggestions(query, Math.max(2, size / 4));

        int totalCount = titleSuggestions.size() + authorSuggestions.size() + genreSuggestions.size();

        return SuggestionResponse.builder()
                .titleSuggestions(titleSuggestions)
                .authorSuggestions(authorSuggestions)
                .genreSuggestions(genreSuggestions)
                .query(query)
                .totalCount(totalCount)
                .build();
    }

    /**
     * Get title suggestions based on query
     */
    public List<SuggestionItem> getTitleSuggestions(String query, int size) {
        log.info("Getting title suggestions for query: {}, size: {}", query, size);

        List<BookDocument> books = bookSearchRepository.findTitleSuggestions(query);

        // Limit results and convert to suggestion items
        return books.stream()
                .limit(size)
                .filter(book -> book.getTitle() != null)
                .map(book -> SuggestionItem.builder()
                        .text(book.getTitle())
                        .highlighted(highlightText(book.getTitle(), query))
                        .type("title")
                        .score(calculateScore(book.getTitle(), query))
                        .metadata(book.getId())
                        .build())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Get author suggestions based on query
     */
    public List<SuggestionItem> getAuthorSuggestions(String query, int size) {
        log.info("Getting author suggestions for query: {}, size: {}", query, size);

        List<BookDocument> books = bookSearchRepository.findAuthorSuggestions(query);

        // Limit results and convert to suggestion items
        return books.stream()
                .limit(size)
                .filter(book -> book.getAuthor() != null)
                .map(book -> SuggestionItem.builder()
                        .text(book.getAuthor())
                        .highlighted(highlightText(book.getAuthor(), query))
                        .type("author")
                        .score(calculateScore(book.getAuthor(), query))
                        .metadata(book.getAuthor()) // Use author name as metadata
                        .build())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Get genre suggestions based on query
     */
    public List<SuggestionItem> getGenreSuggestions(String query, int size) {
        log.info("Getting genre suggestions for query: {}, size: {}", query, size);

        List<BookDocument> books = bookSearchRepository.findGenreSuggestions(query);

        // Extract unique genres from the results
        return books.stream()
                .flatMap(book -> book.getGenres() != null ? book.getGenres().stream() : java.util.stream.Stream.empty())
                .filter(genre -> genre != null && genre.toLowerCase().startsWith(query.toLowerCase()))
                .distinct()
                .limit(size)
                .map(genre -> SuggestionItem.builder()
                        .text(genre)
                        .highlighted(highlightText(genre, query))
                        .type("genre")
                        .score(calculateScore(genre, query))
                        .metadata(genre)
                        .build())
                .collect(Collectors.toList());
    }

    private Sort buildSort(String sortBy, String sortDir) {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, sortBy);
    }

    private SearchResponse<BookDocument> toSearchResponse(Page<BookDocument> page) {
        return SearchResponse.<BookDocument>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    // ==================== HELPER METHODS ====================

    /**
     * Highlight matching parts of text
     */
    private String highlightText(String text, String query) {
        if (text == null || query == null || query.trim().isEmpty()) {
            return text;
        }

        String lowerText = text.toLowerCase();
        String lowerQuery = query.toLowerCase();

        int index = lowerText.indexOf(lowerQuery);
        if (index >= 0) {
            String before = text.substring(0, index);
            String match = text.substring(index, index + query.length());
            String after = text.substring(index + query.length());
            return before + "<mark>" + match + "</mark>" + after;
        }

        return text;
    }

    /**
     * Calculate relevance score for suggestion
     */
    private Double calulateScore(String text, String query) {
        if (text == null || query == null) {
            return 0.0;
        }

        String lowerText = text.toLowerCase();
        String lowerQuery = query.toLowerCase();

        // Exact match gets highest score
        if (lowerText.equals(lowerQuery)) {
            return 1.0;
        }

        // Starts with query gets high score
        if (lowerText.startsWith(lowerQuery)) {
            return 0.9;
        }

        // Contains query gets medium score
        if (lowerText.contains(lowerQuery)) {
            return 0.7;
        }

        // Lower score for fuzzy matches (simple implementation)
        return 0.5;
    }
}

