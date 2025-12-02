package com.dathihi.search.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookSearchRequest {
    private String query;
    private String genre;
    private String author;
    private String status;
    
    @Builder.Default
    private int page = 0;
    
    @Builder.Default
    private int size = 20;
    
    private String sortBy;
    
    @Builder.Default
    private String sortDir = "desc";
}

