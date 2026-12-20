package ma.affilatelink.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<ApiError> errors
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ApiError(int status, String field, String message) {
        String asText() {
            return field == null ? message : field + ": " + message;
        }
    }

    public static ApiResponse of(HttpStatus status, String message, String path) {
        return new ApiResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, path, null);
    }

    public static ApiResponse ofErrors(HttpStatus status, List<ApiError> errors, String path) {
        return new ApiResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(),
                errors.get(0).asText(), path, errors);
    }
}
