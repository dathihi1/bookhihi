package com.dathihi.comment.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.*;

import java.time.LocalDateTime;

@Document(collection = "comments")
@CompoundIndexes({
        @CompoundIndex(name = "book_created_idx", def = "{'bookId': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "chapter_created_idx", def = "{'chapterId': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "user_created_idx", def = "{'userId': 1, 'createdAt': -1}")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comment {

    @Id
    private String id;

    private Long bookId; // Reference to book (can be null if comment on chapter)

    private String chapterId; // Reference to chapter (optional, MongoDB ObjectId)

    private String userId; // From JWT token

    private String content;

    private String parentCommentId; // For nested replies (optional)

    private Integer likeCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Builder.Default
    private CommentStatus status = CommentStatus.ACTIVE;

    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (likeCount == null)
            likeCount = 0;
    }

    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum CommentStatus {
        ACTIVE,
        DELETED,
        FLAGGED
    }
}
