package com.dathihi.payment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    @Builder.Default
    private int code = 1000;

    private String message;

    private T result;

    private LocalDateTime timestamp;

    private String path;

    private Map<String, Object> errors;

    public ApiResponse() {
        this.timestamp = LocalDateTime.now();
    }

    public static <T> ApiResponse<T> success(T result, String message) {
        return ApiResponse.<T>builder()
                .code(1000)
                .message(message)
                .result(result)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(T result) {
        return ApiResponse.<T>builder()
                .code(1000)
                .message("Success")
                .result(result)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .code(4000)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return ApiResponse.<T>builder()
                .code(code)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(int code, String message, T result) {
        return ApiResponse.<T>builder()
                .code(code)
                .message(message)
                .result(result)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> created(T result) {
        return ApiResponse.<T>builder()
                .code(1001)
                .message("Resource created successfully")
                .result(result)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> updated(T result) {
        return ApiResponse.<T>builder()
                .code(1002)
                .message("Resource updated successfully")
                .result(result)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> deleted(String resource) {
        return ApiResponse.<T>builder()
                .code(1003)
                .message(resource + " deleted successfully")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> notFound(String resource) {
        return ApiResponse.<T>builder()
                .code(4004)
                .message(resource + " not found")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> validationError(String field, String message) {
        return ApiResponse.<T>builder()
                .code(4005)
                .message("Validation error: " + message)
                .errors(Map.of(field, message))
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> unauthorized() {
        return ApiResponse.<T>builder()
                .code(4001)
                .message("Unauthorized access")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> forbidden() {
        return ApiResponse.<T>builder()
                .code(4003)
                .message("Access forbidden")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> tooManyRequests() {
        return ApiResponse.<T>builder()
                .code(4009)
                .message("Too many requests. Please try again later.")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> internalServerError(String message) {
        return ApiResponse.<T>builder()
                .code(5000)
                .message("Internal server error: " + message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> serviceUnavailable() {
        return ApiResponse.<T>builder()
                .code(5003)
                .message("Service temporarily unavailable")
                .timestamp(LocalDateTime.now())
                .build();
    }

    public ApiResponse<T> withPath(String path) {
        this.path = path;
        return this;
    }
}