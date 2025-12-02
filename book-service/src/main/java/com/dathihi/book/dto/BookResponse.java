package com.dathihi.book.dto;

import com.dathihi.book.entity.Book;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookResponse {
    private Long id;
    private String title;
    private String author;
    private String description;
    private String coverImage;
    private Set<String> genres;
    private Book.BookStatus status;
    private Long viewCount;
    private Double rating;
    private Integer ratingCount;
    private Integer chapterCount;
    private Boolean featured;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

