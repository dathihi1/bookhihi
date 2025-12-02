package com.dathihi.chapter.dto.response;

import java.time.LocalDateTime;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterResponse {

    private String id;

    private Long bookId;

    private Integer chapterNumber;

    private String title;

    private String content;

    private Integer wordCount;

    private LocalDateTime publishedDate;

    private LocalDateTime updatedDate;

    private Boolean isPremium;

    private Long viewCount;
}
