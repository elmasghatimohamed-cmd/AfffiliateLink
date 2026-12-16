package ma.affilatelink.security.token;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateApiTokenRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull ApiTokenLifetime lifetime) {
}
