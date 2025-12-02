package com.dathihi.chapter.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

import lombok.*;

/**
 * DTO for chapter list - excludes content for faster loading
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterSummary implements Serializable {
    private String id;
    private Long bookId;
    private Integer chapterNumber;
    private String title;
    private Integer wordCount;
    private LocalDateTime publishedDate;
    private Boolean isPremium;
    private Long viewCount;
}
