package com.dathihi.chapter.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterUpdateRequest {

    private String title;

    private String content;

    private Boolean isPremium;
}
