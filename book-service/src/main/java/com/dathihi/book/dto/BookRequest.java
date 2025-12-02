package com.dathihi.book.dto;

import com.dathihi.book.entity.Book;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookRequest {
    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Author is required")
    private String author;

    private String description;
    private String coverImage;
    private Set<String> genres;
    private Book.BookStatus status;
    private Boolean featured;
}

