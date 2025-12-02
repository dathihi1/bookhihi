package com.dathihi.search.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SuggestionRequest {

    /**
     * The search query for suggestions
     */
    private String query;

    /**
     * Maximum number of suggestions to return (default: 10)
     */
    @Builder.Default
    private int size = 10;

    /**
     * Minimum characters before showing suggestions (default: 2)
     */
    @Builder.Default
    private int minChars = 2;

    /**
     * Types of suggestions to include
     */
    @Builder.Default
    private SuggestionType[] types = {SuggestionType.TITLE, SuggestionType.AUTHOR};

    public enum SuggestionType {
        TITLE, AUTHOR, GENRE
    }
}