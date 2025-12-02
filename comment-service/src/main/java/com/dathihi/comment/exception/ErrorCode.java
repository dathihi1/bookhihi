package com.dathihi.comment.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    // General errors
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Invalid message key", HttpStatus.BAD_REQUEST),

    // Comment errors
    COMMENT_NOT_FOUND(2001, "Comment not found", HttpStatus.NOT_FOUND),
    COMMENT_ALREADY_DELETED(2002, "Comment has been deleted", HttpStatus.BAD_REQUEST),

    // Movie errors
    MOVIE_NOT_FOUND(3001, "Movie not found", HttpStatus.NOT_FOUND),
    MOVIE_SERVICE_UNAVAILABLE(3002, "Movie service is unavailable", HttpStatus.SERVICE_UNAVAILABLE),

    // Authorization errors
    UNAUTHORIZED(4001, "You are not authorized to perform this action", HttpStatus.FORBIDDEN),
    UNAUTHENTICATED(4002, "You need to be authenticated", HttpStatus.UNAUTHORIZED),

    // Validation errors
    INVALID_INPUT(5001, "Invalid input", HttpStatus.BAD_REQUEST);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
