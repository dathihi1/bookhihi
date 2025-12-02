package com.dathihi.chapter.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.*;

@Document(collection = "chapters")
@CompoundIndexes({
    @CompoundIndex(name = "book_chapter_idx", def = "{'bookId': 1, 'chapterNumber': 1}", unique = true),
    @CompoundIndex(name = "book_published_idx", def = "{'bookId': 1, 'publishedDate': -1}")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Chapter {

    @Id
    private String id;

    private Long bookId;

    private Integer chapterNumber;

    private String title;

    private String content; // Full chapter content

    private Integer wordCount;

    private LocalDateTime publishedDate;

    private LocalDateTime updatedDate;

    private Boolean isPremium;

    private Long viewCount;

    public void onCreate() {
        publishedDate = LocalDateTime.now();
        updatedDate = LocalDateTime.now();
        if (viewCount == null) viewCount = 0L;
        if (isPremium == null) isPremium = false;
        if (wordCount == null) wordCount = 0;
    }

    public void onUpdate() {
        updatedDate = LocalDateTime.now();
    }
}
