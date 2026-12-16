package ma.affilatelink.security.token;

import java.time.Instant;

public record ApiTokenResponse(Long id, String name, Instant createdAt, Instant expiresAt, Instant revokedAt) {

    static ApiTokenResponse from(ApiToken t) {
        return new ApiTokenResponse(t.getId(), t.getName(), t.getCreatedAt(), t.getExpiresAt(), t.getRevokedAt());
    }
}
