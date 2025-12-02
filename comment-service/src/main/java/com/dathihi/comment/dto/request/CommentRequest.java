package com.dathihi.comment.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentRequest {

    @NotNull(message = "Book ID is required")
    private Long bookId;

    private String chapterId; // Optional - for chapter-specific comments

    @NotBlank(message = "Content cannot be empty")
    @Size(min = 1, max = 2000, message = "Content must be between 1 and 2000 characters")
    private String content;

    private String parentCommentId; // Optional - for replies
}
