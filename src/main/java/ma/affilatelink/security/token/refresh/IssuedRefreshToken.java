package ma.affilatelink.security.token.refresh;

import java.time.Instant;
import java.util.UUID;

public record IssuedRefreshToken(String value, UUID familyId, Instant expiresAt) {
    @Override
    public String toString() {
        return "IssuedRefreshToken[familyId=" + familyId + ", expiresAt=" + expiresAt + "]";
    }
}