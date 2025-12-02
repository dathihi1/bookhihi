package com.dathihi.chapter.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.dathihi.chapter.dto.request.ChapterRequest;
import com.dathihi.chapter.dto.request.ChapterUpdateRequest;
import com.dathihi.chapter.dto.response.ChapterResponse;
import com.dathihi.chapter.entity.Chapter;

@Mapper(componentModel = "spring")
public interface ChapterMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "publishedDate", ignore = true)
    @Mapping(target = "updatedDate", ignore = true)
    @Mapping(target = "viewCount", ignore = true)
    @Mapping(target = "wordCount", expression = "java(calculateWordCount(request.getContent()))")
    Chapter toChapter(ChapterRequest request);

    ChapterResponse toChapterResponse(Chapter chapter);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "bookId", ignore = true)
    @Mapping(target = "chapterNumber", ignore = true)
    @Mapping(target = "publishedDate", ignore = true)
    @Mapping(target = "updatedDate", ignore = true)
    @Mapping(target = "viewCount", ignore = true)
    @Mapping(
            target = "wordCount",
            expression =
                    "java(request.getContent() != null ? calculateWordCount(request.getContent()) : chapter.getWordCount())")
    void updateChapter(@MappingTarget Chapter chapter, ChapterUpdateRequest request);

    default Integer calculateWordCount(String content) {
        if (content == null || content.trim().isEmpty()) {
            return 0;
        }
        return content.trim().split("\\s+").length;
    }
}
