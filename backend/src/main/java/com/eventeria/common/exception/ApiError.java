package com.eventeria.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(HttpStatusCode status, String message, String path) {
        return of(status, message, path, null);
    }

    public static ApiError of(HttpStatusCode status, String message, String path, Map<String, String> fieldErrors) {
        String reason = HttpStatus.resolve(status.value()) != null
                ? HttpStatus.valueOf(status.value()).getReasonPhrase()
                : String.valueOf(status.value());
        return new ApiError(Instant.now(), status.value(), reason, message, path, fieldErrors);
    }
}
