package com.dathihi.book.service;

import com.dathihi.book.dto.BookRequest;
import com.dathihi.book.dto.BookResponse;
import com.dathihi.book.dto.PageResponse;
import com.dathihi.book.entity.Book;
import com.dathihi.book.mapper.BookMapper;
import com.dathihi.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookService {
    private final BookRepository bookRepository;
    private final BookMapper bookMapper;

    public PageResponse<BookResponse> getAllBooks(int page, int size, String sort, String genre, String status, String search) {
        Sort sortOrder = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortOrder);
        
        Page<Book> bookPage;
        
        if (search != null && !search.isEmpty()) {
            bookPage = bookRepository.searchBooks(search, pageable);
        } else if (genre != null && !genre.isEmpty() && status != null && !status.isEmpty()) {
            bookPage = bookRepository.findByGenreAndStatus(genre, Book.BookStatus.valueOf(status.toUpperCase()), pageable);
        } else if (genre != null && !genre.isEmpty()) {
            bookPage = bookRepository.findByGenre(genre, pageable);
        } else if (status != null && !status.isEmpty()) {
            bookPage = bookRepository.findByStatus(Book.BookStatus.valueOf(status.toUpperCase()), pageable);
        } else {
            bookPage = bookRepository.findAll(pageable);
        }

        return toPageResponse(bookPage);
    }

    public BookResponse getBookById(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        return bookMapper.toResponse(book);
    }

    @Transactional
    public BookResponse createBook(BookRequest request) {
        Book book = bookMapper.toEntity(request);
        book = bookRepository.save(book);
        log.info("Created book: {}", book.getTitle());
        return bookMapper.toResponse(book);
    }

    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        bookMapper.updateEntity(book, request);
        book = bookRepository.save(book);
        log.info("Updated book: {}", book.getTitle());
        return bookMapper.toResponse(book);
    }

    @Transactional
    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
        log.info("Deleted book with id: {}", id);
    }

    public List<BookResponse> getFeaturedBooks() {
        return bookRepository.findByFeaturedTrue().stream()
                .map(bookMapper::toResponse)
                .toList();
    }

    public PageResponse<BookResponse> getRanking(String type, String period, int size) {
        Pageable pageable = PageRequest.of(0, size);
        Page<Book> bookPage;

        switch (type.toLowerCase()) {
            case "rating":
                bookPage = bookRepository.findTopByRating(pageable);
                break;
            case "newest":
                bookPage = bookRepository.findNewest(pageable);
                break;
            case "chapters":
                bookPage = bookRepository.findAll(PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "chapterCount")));
                break;
            default: // views
                bookPage = bookRepository.findTopByViewCount(pageable);
        }

        return toPageResponse(bookPage);
    }

    @Transactional
    public BookResponse incrementViewCount(Long id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        book.setViewCount(book.getViewCount() + 1);
        book = bookRepository.save(book);
        return bookMapper.toResponse(book);
    }

    @Transactional
    public BookResponse rateBook(Long id, Double rating) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        
        // Calculate new average rating
        double currentTotal = book.getRating() * book.getRatingCount();
        int newCount = book.getRatingCount() + 1;
        double newRating = (currentTotal + rating) / newCount;
        
        book.setRating(Math.round(newRating * 10.0) / 10.0); // Round to 1 decimal
        book.setRatingCount(newCount);
        book = bookRepository.save(book);
        
        return bookMapper.toResponse(book);
    }

    @Transactional
    public BookResponse updateChapterCount(Long id, Integer count) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));
        book.setChapterCount(count);
        book = bookRepository.save(book);
        return bookMapper.toResponse(book);
    }

    public List<String> getAllGenres() {
        return bookRepository.findAllGenres();
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isEmpty()) {
            return Sort.by(Sort.Direction.DESC, "updatedAt");
        }
        String[] parts = sort.split(",");
        String field = parts[0];
        Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("asc") 
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private PageResponse<BookResponse> toPageResponse(Page<Book> page) {
        return PageResponse.<BookResponse>builder()
                .content(page.getContent().stream().map(bookMapper::toResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }
}

