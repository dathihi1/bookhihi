package com.dathihi.chapter.service;

import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.dathihi.chapter.config.CacheConfig;
import com.dathihi.chapter.dto.ChapterSummary;
import com.dathihi.chapter.dto.request.ChapterRequest;
import com.dathihi.chapter.dto.request.ChapterUpdateRequest;
import com.dathihi.chapter.dto.response.ChapterResponse;
import com.dathihi.chapter.dto.response.PageResponse;
import com.dathihi.chapter.entity.Chapter;
import com.dathihi.chapter.exception.AppException;
import com.dathihi.chapter.exception.ErrorCode;
import com.dathihi.chapter.mapper.ChapterMapper;
import com.dathihi.chapter.repository.ChapterRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class ChapterService {

    ChapterRepository chapterRepository;
    ChapterMapper chapterMapper;

    @CacheEvict(value = CacheConfig.CHAPTER_LIST_CACHE, key = "#request.bookId")
    public ChapterResponse createChapter(ChapterRequest request) {
        log.info("Creating new chapter: Book {} - Chapter {}", request.getBookId(), request.getChapterNumber());

        // Check if chapter already exists
        if (chapterRepository.existsByBookIdAndChapterNumber(request.getBookId(), request.getChapterNumber())) {
            throw new AppException(ErrorCode.CHAPTER_ALREADY_EXISTS);
        }

        Chapter chapter = chapterMapper.toChapter(request);
        chapter.onCreate();
        chapter = chapterRepository.save(chapter);

        return chapterMapper.toChapterResponse(chapter);
    }

    /**
     * Get paginated chapter list (without content for faster loading)
     */
    @Cacheable(value = CacheConfig.CHAPTER_LIST_CACHE, key = "#bookId + '-' + #page + '-' + #size")
    public PageResponse<ChapterSummary> getChaptersByBookIdPaginated(Long bookId, int page, int size) {
        log.info("Fetching chapters for book: {} (page: {}, size: {})", bookId, page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by("chapterNumber").ascending());
        Page<Chapter> chapters = chapterRepository.findChapterSummariesByBookId(bookId, pageable);

        List<ChapterSummary> summaries =
                chapters.getContent().stream().map(this::toChapterSummary).toList();

        return PageResponse.<ChapterSummary>builder()
                .content(summaries)
                .page(chapters.getNumber())
                .size(chapters.getSize())
                .totalElements(chapters.getTotalElements())
                .totalPages(chapters.getTotalPages())
                .first(chapters.isFirst())
                .last(chapters.isLast())
                .build();
    }

    /**
     * Get all chapters for a book (backward compatibility)
     */
    public List<ChapterResponse> getChaptersByBookId(Long bookId) {
        log.info("Fetching all chapters for book: {}", bookId);
        return chapterRepository.findByBookIdOrderByChapterNumberAsc(bookId).stream()
                .map(chapterMapper::toChapterResponse)
                .toList();
    }

    /**
     * Get chapter content (cached separately with longer TTL)
     */
    @Cacheable(value = CacheConfig.CHAPTER_CONTENT_CACHE, key = "#id")
    public ChapterResponse getChapterById(String id) {
        log.info("Fetching chapter with id: {}", id);
        Chapter chapter =
                chapterRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        // Increment view count asynchronously would be better
        incrementViewCount(chapter);

        return chapterMapper.toChapterResponse(chapter);
    }

    /**
     * Get chapter by book and number (cached)
     */
    @Cacheable(value = CacheConfig.CHAPTER_CONTENT_CACHE, key = "#bookId + '-' + #chapterNumber")
    public ChapterResponse getChapterByBookAndNumber(Long bookId, Integer chapterNumber) {
        log.info("Fetching book {} chapter {}", bookId, chapterNumber);
        Chapter chapter = chapterRepository
                .findByBookIdAndChapterNumber(bookId, chapterNumber)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        incrementViewCount(chapter);

        return chapterMapper.toChapterResponse(chapter);
    }

    @Caching(
            evict = {
                @CacheEvict(value = CacheConfig.CHAPTER_CONTENT_CACHE, key = "#id"),
                @CacheEvict(value = CacheConfig.CHAPTER_LIST_CACHE, allEntries = true)
            })
    public ChapterResponse updateChapter(String id, ChapterUpdateRequest request) {
        log.info("Updating chapter with id: {}", id);
        Chapter chapter =
                chapterRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        chapterMapper.updateChapter(chapter, request);
        chapter.onUpdate();
        chapter = chapterRepository.save(chapter);

        return chapterMapper.toChapterResponse(chapter);
    }

    @Caching(
            evict = {
                @CacheEvict(value = CacheConfig.CHAPTER_CONTENT_CACHE, key = "#id"),
                @CacheEvict(value = CacheConfig.CHAPTER_LIST_CACHE, allEntries = true)
            })
    public void deleteChapter(String id) {
        log.info("Deleting chapter with id: {}", id);
        if (!chapterRepository.existsById(id)) {
            throw new AppException(ErrorCode.CHAPTER_NOT_FOUND);
        }
        chapterRepository.deleteById(id);
    }

    @Cacheable(value = CacheConfig.CHAPTER_METADATA_CACHE, key = "'next-' + #currentChapterId")
    public ChapterResponse getNextChapter(String currentChapterId) {
        log.info("Finding next chapter after: {}", currentChapterId);
        Chapter currentChapter = chapterRepository
                .findById(currentChapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        Optional<Chapter> nextChapter =
                chapterRepository.findFirstByBookIdAndChapterNumberGreaterThanOrderByChapterNumberAsc(
                        currentChapter.getBookId(), currentChapter.getChapterNumber());

        return nextChapter.map(chapterMapper::toChapterResponse).orElse(null);
    }

    @Cacheable(value = CacheConfig.CHAPTER_METADATA_CACHE, key = "'prev-' + #currentChapterId")
    public ChapterResponse getPreviousChapter(String currentChapterId) {
        log.info("Finding previous chapter before: {}", currentChapterId);
        Chapter currentChapter = chapterRepository
                .findById(currentChapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        if (currentChapter.getChapterNumber() <= 1) {
            return null;
        }

        Optional<Chapter> previousChapter =
                chapterRepository.findFirstByBookIdAndChapterNumberLessThanOrderByChapterNumberDesc(
                        currentChapter.getBookId(), currentChapter.getChapterNumber());

        return previousChapter.map(chapterMapper::toChapterResponse).orElse(null);
    }

    @Cacheable(value = CacheConfig.CHAPTER_METADATA_CACHE, key = "'count-' + #bookId")
    public Long getChapterCountByBookId(Long bookId) {
        log.info("Counting chapters for book: {}", bookId);
        return chapterRepository.countByBookId(bookId);
    }

    /**
     * Get chapters in a range (useful for batch loading)
     */
    public List<ChapterResponse> getChaptersInRange(Long bookId, int fromChapter, int toChapter) {
        log.info("Fetching chapters {}-{} for book {}", fromChapter, toChapter, bookId);
        return chapterRepository.findByBookIdAndChapterNumberRange(bookId, fromChapter, toChapter).stream()
                .map(chapterMapper::toChapterResponse)
                .toList();
    }

    private void incrementViewCount(Chapter chapter) {
        chapter.setViewCount(chapter.getViewCount() + 1);
        chapterRepository.save(chapter);
    }

    private ChapterSummary toChapterSummary(Chapter chapter) {
        return ChapterSummary.builder()
                .id(chapter.getId())
                .bookId(chapter.getBookId())
                .chapterNumber(chapter.getChapterNumber())
                .title(chapter.getTitle())
                .wordCount(chapter.getWordCount())
                .publishedDate(chapter.getPublishedDate())
                .isPremium(chapter.getIsPremium())
                .viewCount(chapter.getViewCount())
                .build();
    }
}
