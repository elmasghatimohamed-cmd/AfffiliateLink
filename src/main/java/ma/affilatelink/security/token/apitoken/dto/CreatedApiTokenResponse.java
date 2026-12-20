package ma.affilatelink.security.token.apitoken.dto;

import java.time.Instant;

public record CreatedApiTokenResponse(Long id, String name, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "CreatedApiTokenResponse[id=" + id + ", token=***]";
    }
}
