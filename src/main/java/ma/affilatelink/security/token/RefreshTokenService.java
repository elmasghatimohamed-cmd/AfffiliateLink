package ma.affilatelink.security.token;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.security.config.JwtProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository repository;
    private final JwtProperties properties;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public IssuedRefreshToken issueNewFamily(Long profileId) {
        return issue(profileId, UUID.randomUUID());
    }

    @Transactional
    public IssuedRefreshToken issue(Long profileId, UUID familyId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        repository.save(new RefreshToken(profileId, hash(rawToken), familyId, now, expiresAt));

        return new IssuedRefreshToken(rawToken, familyId, expiresAt);
    }

    @Transactional
    public Optional<RefreshToken> consume(String rawToken) {
        Instant now = clock.instant();
        return repository.findByTokenHash(hash(rawToken))
                .filter(token -> token.isActive(now))
                .map(token -> {
                    token.revoke(now);
                    return token;
                });
    }

    @Transactional
    public void revokeFamily(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> repository.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}