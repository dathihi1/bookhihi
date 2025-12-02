package com.dathihi.chapter.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error"),
    CHAPTER_NOT_FOUND(2001, "Chapter not found"),
    CHAPTER_ALREADY_EXISTS(2002, "Chapter already exists for this book"),
    INVALID_INPUT(2003, "Invalid input data"),
    UNAUTHORIZED(2004, "Unauthorized access");

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    private final int code;
    private final String message;
}
