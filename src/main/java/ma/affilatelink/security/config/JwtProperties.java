package ma.affilatelink.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Base64;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        String secret,
        Duration accessTokenTtl,
        Duration refreshTokenTtl
) {
    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("security.jwt.secret must be provided");
        }
        if (Base64.getDecoder().decode(secret).length < 32) {
            throw new IllegalStateException("security.jwt.secret must be at least 256 bits (HS256)");
        }
    }
}
