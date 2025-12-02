package com.dathihi.file.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileUploadResponse {
    private String url;
    private String fileName;
    private Long size;
    private String contentType;
}

