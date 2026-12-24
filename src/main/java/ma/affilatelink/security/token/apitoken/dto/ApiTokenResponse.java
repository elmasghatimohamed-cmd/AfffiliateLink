package ma.affilatelink.security.token.apitoken.dto;

import ma.affilatelink.security.token.apitoken.ApiToken;

import java.time.Instant;

public record ApiTokenResponse(Long id, String name, Instant createdAt, Instant expiresAt, Instant revokedAt) {

    public static ApiTokenResponse from(ApiToken t) {
        return new ApiTokenResponse(t.getId(), t.getName(), t.getCreatedAt(), t.getExpiresAt(), t.getRevokedAt());
    }
}
