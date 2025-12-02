package com.dathihi.search.consumer;

import com.dathihi.search.document.BookDocument;
import com.dathihi.search.service.BookSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Listens to book events from Kafka for real-time search index updates
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookEventConsumer {

    private final BookSearchService bookSearchService;

    @KafkaListener(topics = "book-created", groupId = "search-service")
    public void handleBookCreated(BookDocument book) {
        log.info("Received book-created event: {}", book.getId());
        try {
            bookSearchService.indexBook(book);
            log.info("Indexed new book: {}", book.getId());
        } catch (Exception e) {
            log.error("Failed to index book: {}", book.getId(), e);
        }
    }

    @KafkaListener(topics = "book-updated", groupId = "search-service")
    public void handleBookUpdated(BookDocument book) {
        log.info("Received book-updated event: {}", book.getId());
        try {
            bookSearchService.indexBook(book);
            log.info("Updated book in index: {}", book.getId());
        } catch (Exception e) {
            log.error("Failed to update book in index: {}", book.getId(), e);
        }
    }

    @KafkaListener(topics = "book-deleted", groupId = "search-service")
    public void handleBookDeleted(String bookId) {
        log.info("Received book-deleted event: {}", bookId);
        try {
            bookSearchService.deleteBook(bookId);
            log.info("Deleted book from index: {}", bookId);
        } catch (Exception e) {
            log.error("Failed to delete book from index: {}", bookId, e);
        }
    }
}

