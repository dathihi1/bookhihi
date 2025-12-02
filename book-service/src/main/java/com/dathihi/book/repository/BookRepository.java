package com.dathihi.book.repository;

import com.dathihi.book.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    
    Page<Book> findByStatus(Book.BookStatus status, Pageable pageable);
    
    @Query("SELECT b FROM Book b WHERE :genre MEMBER OF b.genres")
    Page<Book> findByGenre(@Param("genre") String genre, Pageable pageable);
    
    @Query("SELECT b FROM Book b WHERE :genre MEMBER OF b.genres AND b.status = :status")
    Page<Book> findByGenreAndStatus(@Param("genre") String genre, @Param("status") Book.BookStatus status, Pageable pageable);
    
    @Query("SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(b.author) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Book> searchBooks(@Param("search") String search, Pageable pageable);
    
    List<Book> findByFeaturedTrue();
    
    Page<Book> findByFeaturedTrue(Pageable pageable);
    
    @Query("SELECT b FROM Book b ORDER BY b.viewCount DESC")
    Page<Book> findTopByViewCount(Pageable pageable);
    
    @Query("SELECT b FROM Book b ORDER BY b.rating DESC")
    Page<Book> findTopByRating(Pageable pageable);
    
    @Query("SELECT b FROM Book b ORDER BY b.updatedAt DESC")
    Page<Book> findLatestUpdated(Pageable pageable);
    
    @Query("SELECT b FROM Book b ORDER BY b.createdAt DESC")
    Page<Book> findNewest(Pageable pageable);
    
    @Query("SELECT DISTINCT g FROM Book b JOIN b.genres g")
    List<String> findAllGenres();
}

