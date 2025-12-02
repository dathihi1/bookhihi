package com.dathihi.chapter.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import com.dathihi.chapter.entity.Chapter;

@Repository
public interface ChapterRepository extends MongoRepository<Chapter, String> {

    // Paginated chapter list for a book
    Page<Chapter> findByBookIdOrderByChapterNumberAsc(Long bookId, Pageable pageable);

    // Non-paginated list (for backward compatibility)
    List<Chapter> findByBookIdOrderByChapterNumberAsc(Long bookId);

    // Get chapter summaries only (exclude content for faster loading)
    @Query(value = "{ 'bookId': ?0 }", fields = "{ 'content': 0 }")
    Page<Chapter> findChapterSummariesByBookId(Long bookId, Pageable pageable);

    // Find by book and chapter number
    Optional<Chapter> findByBookIdAndChapterNumber(Long bookId, Integer chapterNumber);

    // Check existence
    boolean existsByBookIdAndChapterNumber(Long bookId, Integer chapterNumber);

    // Delete all chapters for a book
    void deleteByBookId(Long bookId);

    // Count chapters for a book
    Long countByBookId(Long bookId);

    // Get top viewed chapters
    List<Chapter> findTop10ByOrderByViewCountDesc();

    // Get chapters in a range (for batch loading)
    @Query("{ 'bookId': ?0, 'chapterNumber': { $gte: ?1, $lte: ?2 } }")
    List<Chapter> findByBookIdAndChapterNumberRange(Long bookId, int fromChapter, int toChapter);

    // Get next chapter (returns first chapter with number > current, sorted ascending)
    Optional<Chapter> findFirstByBookIdAndChapterNumberGreaterThanOrderByChapterNumberAsc(
            Long bookId, Integer chapterNumber);

    // Get previous chapter (returns first chapter with number < current, sorted descending)
    Optional<Chapter> findFirstByBookIdAndChapterNumberLessThanOrderByChapterNumberDesc(
            Long bookId, Integer chapterNumber);
}
