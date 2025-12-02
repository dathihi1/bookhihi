package com.dathihi.comment.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentUpdateRequest {

    @Size(min = 1, max = 2000, message = "Content must be between 1 and 2000 characters")
    private String content;
}
