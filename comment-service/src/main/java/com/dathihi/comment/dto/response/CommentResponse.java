package com.dathihi.comment.dto.response;

import com.dathihi.comment.entity.Comment.CommentStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentResponse {
    private String id;
    private Long bookId;
    private String chapterId;
    private String userId;
    private String content;
    private String parentCommentId;
    private Long likeCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private CommentStatus status;
}
