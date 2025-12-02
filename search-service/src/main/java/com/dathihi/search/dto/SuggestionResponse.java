package com.dathihi.search.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SuggestionResponse {

    /**
     * List of title suggestions with highlights
     */
    private List<SuggestionItem> titleSuggestions;

    /**
     * List of author suggestions with highlights
     */
    private List<SuggestionItem> authorSuggestions;

    /**
     * List of genre suggestions with highlights
     */
    private List<SuggestionItem> genreSuggestions;

    /**
     * Total number of suggestions returned
     */
    private int totalCount;

    /**
     * Query used for generating suggestions
     */
    private String query;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SuggestionItem {
        /**
         * The suggested text
         */
        private String text;

        /**
         * Highlighted version of the suggestion (with matching parts marked)
         */
        private String highlighted;

        /**
         * Type of suggestion (title, author, genre)
         */
        private String type;

        /**
         * Confidence score (0.0 to 1.0)
         */
        private Double score;

        /**
         * Optional metadata (book id, author id, etc.)
         */
        private String metadata;
    }
}