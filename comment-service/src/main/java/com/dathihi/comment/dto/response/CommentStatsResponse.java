package com.dathihi.comment.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentStatsResponse {
    private Long totalComments;
    private Double averageRating;
}
