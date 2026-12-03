package ma.affilatelink.common;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public record ApiResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
    public static ApiResponse of(HttpStatus status, String message, String path) {
        return new ApiResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, path);
    }
}
