package tn.isetkebili.transaction.dto;

import java.time.LocalDateTime;

public record ApiError(LocalDateTime timestamp, int status, String error, String message, String path, Long transactionId) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, null);
    }

    public static ApiError of(int status, String error, String message, String path, Long transactionId) {
        return new ApiError(LocalDateTime.now(), status, error, message, path, transactionId);
    }
}
