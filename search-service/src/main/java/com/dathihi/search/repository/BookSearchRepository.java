package com.dathihi.search.repository;

import com.dathihi.search.document.BookDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookSearchRepository extends ElasticsearchRepository<BookDocument, String> {

    // Search by title
    Page<BookDocument> findByTitleContaining(String title, Pageable pageable);

    // Search by author
    Page<BookDocument> findByAuthorContaining(String author, Pageable pageable);

    // Search by genre
    Page<BookDocument> findByGenresContaining(String genre, Pageable pageable);

    // Search by status
    Page<BookDocument> findByStatus(String status, Pageable pageable);

    // Full-text search across multiple fields
    @Query("""
        {
            "bool": {
                "should": [
                    {"match": {"title": {"query": "?0", "boost": 3}}},
                    {"match": {"author": {"query": "?0", "boost": 2}}},
                    {"match": {"description": {"query": "?0", "boost": 1}}},
                    {"match": {"genres": {"query": "?0", "boost": 1.5}}}
                ],
                "minimum_should_match": 1
            }
        }
        """)
    Page<BookDocument> searchAll(String query, Pageable pageable);

    // Find featured books
    List<BookDocument> findByFeaturedTrueOrderByViewCountDesc();

    // Find top rated books
    Page<BookDocument> findByRatingGreaterThanOrderByRatingDesc(Double minRating, Pageable pageable);

    // Find by multiple genres
    Page<BookDocument> findByGenresIn(List<String> genres, Pageable pageable);

    // Prefix search for title suggestions
    @Query("""
        {
            "bool": {
                "must": [
                    {
                        "prefix": {
                            "title.keyword": {
                                "value": "?0"
                            }
                        }
                    }
                ],
                "should": [
                    {
                        "match": {
                            "title": {
                                "query": "?0",
                                "boost": 2.0
                            }
                        }
                    }
                ]
            }
        }
        """)
    List<BookDocument> findTitleSuggestions(String prefix);

    // Prefix search for author suggestions
    @Query("""
        {
            "bool": {
                "must": [
                    {
                        "prefix": {
                            "author.keyword": {
                                "value": "?0"
                            }
                        }
                    }
                ],
                "should": [
                    {
                        "match": {
                            "author": {
                                "query": "?0",
                                "boost": 2.0
                            }
                        }
                    }
                ]
            }
        }
        """)
    List<BookDocument> findAuthorSuggestions(String prefix);

    // Find unique genres starting with prefix (using terms aggregation)
    @Query("""
        {
            "size": 0,
            "aggs": {
                "genres": {
                    "terms": {
                        "field": "genres.keyword",
                        "include": "?0.*",
                        "size": 10
                    }
                }
            }
        }
        """)
    List<BookDocument> findGenreSuggestions(String prefix);
}

