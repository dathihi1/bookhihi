package com.dathihi.chapter.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterRequest {

    @NotNull(message = "Book ID is required")
    private Long bookId;

    @NotNull(message = "Chapter number is required")
    private Integer chapterNumber;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Content is required")
    private String content;

    private Boolean isPremium;
}
