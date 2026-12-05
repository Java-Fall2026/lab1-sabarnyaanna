package ua.bank.web;

import java.util.List;

public record ApiError(
        int status,
        String error,
        String message,
        String path,
        List<FieldViolation> violations
) {
    public record FieldViolation(String field, String message) {
    }

    public ApiError {
        violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(status, error, message, path, List.of());
    }

    public static ApiError of(int status, String error, String message, String path, List<FieldViolation> violations) {
        return new ApiError(status, error, message, path, violations);
    }
}