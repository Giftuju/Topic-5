package com.campus.courseqa.common;

import java.time.Instant;
import java.util.Map;

/**
 * Uniform JSON body returned for every failed API request, so the frontend
 * (and API tests) can rely on one consistent error shape.
 *
 * @param timestamp   moment the error was produced (UTC)
 * @param status      HTTP status code (e.g. 400, 401, 403, 404, 409)
 * @param error       standard HTTP reason phrase (e.g. "Bad Request")
 * @param code        machine-readable application error code (e.g. "VALIDATION_FAILED")
 * @param message     human-readable explanation that is safe to display to the user
 * @param path        request path that failed
 * @param fieldErrors per-field validation messages (only present for validation failures)
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String error, String code, String message, String path) {
        return new ApiError(Instant.now(), status, error, code, message, path, null);
    }

    public static ApiError of(int status, String error, String code, String message, String path,
                              Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), status, error, code, message, path, fieldErrors);
    }
}
