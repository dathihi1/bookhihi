package com.dathihi.search.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.LocalDateTime;
import java.util.Set;

@Document(indexName = "books")
@Setting(settingPath = "elasticsearch/book-settings.json")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text, analyzer = "vietnamese_analyzer")
    private String title;

    @Field(type = FieldType.Text, analyzer = "vietnamese_analyzer")
    private String author;

    @Field(type = FieldType.Text, analyzer = "vietnamese_analyzer")
    private String description;

    // Completion suggester fields for autocomplete
    @CompletionField(analyzer = "vietnamese_analyzer", searchAnalyzer = "vietnamese_analyzer")
    private String titleSuggest;

    @CompletionField(analyzer = "vietnamese_analyzer", searchAnalyzer = "vietnamese_analyzer")
    private String authorSuggest;

    @Field(type = FieldType.Keyword)
    private Set<String> genres;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Long)
    private Long viewCount;

    @Field(type = FieldType.Double)
    private Double rating;

    @Field(type = FieldType.Integer)
    private Integer ratingCount;

    @Field(type = FieldType.Integer)
    private Integer chapterCount;

    @Field(type = FieldType.Boolean)
    private Boolean featured;

    @Field(type = FieldType.Keyword)
    private String coverImage;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
    private LocalDateTime createdAt;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
    private LocalDateTime updatedAt;
}

