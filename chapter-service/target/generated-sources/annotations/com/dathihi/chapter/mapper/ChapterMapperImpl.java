package com.dathihi.chapter.mapper;

import com.dathihi.chapter.dto.request.ChapterRequest;
import com.dathihi.chapter.dto.request.ChapterUpdateRequest;
import com.dathihi.chapter.dto.response.ChapterResponse;
import com.dathihi.chapter.entity.Chapter;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.44.0.v20251118-1623, environment: Java 21.0.9 (Eclipse Adoptium)"
)
@Component
public class ChapterMapperImpl implements ChapterMapper {

    @Override
    public Chapter toChapter(ChapterRequest request) {
        if ( request == null ) {
            return null;
        }

        Chapter.ChapterBuilder chapter = Chapter.builder();

        chapter.bookId( request.getBookId() );
        chapter.chapterNumber( request.getChapterNumber() );
        chapter.content( request.getContent() );
        chapter.isPremium( request.getIsPremium() );
        chapter.title( request.getTitle() );

        chapter.wordCount( calculateWordCount(request.getContent()) );

        return chapter.build();
    }

    @Override
    public ChapterResponse toChapterResponse(Chapter chapter) {
        if ( chapter == null ) {
            return null;
        }

        ChapterResponse.ChapterResponseBuilder chapterResponse = ChapterResponse.builder();

        chapterResponse.bookId( chapter.getBookId() );
        chapterResponse.chapterNumber( chapter.getChapterNumber() );
        chapterResponse.content( chapter.getContent() );
        chapterResponse.id( chapter.getId() );
        chapterResponse.isPremium( chapter.getIsPremium() );
        chapterResponse.publishedDate( chapter.getPublishedDate() );
        chapterResponse.title( chapter.getTitle() );
        chapterResponse.updatedDate( chapter.getUpdatedDate() );
        chapterResponse.viewCount( chapter.getViewCount() );
        chapterResponse.wordCount( chapter.getWordCount() );

        return chapterResponse.build();
    }

    @Override
    public void updateChapter(Chapter chapter, ChapterUpdateRequest request) {
        if ( request == null ) {
            return;
        }

        chapter.setContent( request.getContent() );
        chapter.setIsPremium( request.getIsPremium() );
        chapter.setTitle( request.getTitle() );

        chapter.setWordCount( request.getContent() != null ? calculateWordCount(request.getContent()) : chapter.getWordCount() );
    }
}
