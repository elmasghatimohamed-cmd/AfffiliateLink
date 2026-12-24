package ma.affilatelink.security.token.refresh;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.security.config.JwtProperties;
import ma.affilatelink.security.token.SecureTokens;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final JwtProperties properties;
    private final Clock clock;

    @Transactional
    public IssuedRefreshToken issueNewFamily(Long profileId) {
        return issue(profileId, UUID.randomUUID());
    }

    @Transactional
    public IssuedRefreshToken issue(Long profileId, UUID familyId) {
        String rawToken = SecureTokens.generate();

        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        repository.save(new RefreshToken(profileId, SecureTokens.hash(rawToken), familyId, now, expiresAt));

        return new IssuedRefreshToken(rawToken, familyId, expiresAt);
    }

    @Transactional
    public Optional<RefreshToken> consume(String rawToken) {
        String tokenHash = SecureTokens.hash(rawToken);
        if (repository.consumeIfActive(tokenHash, clock.instant()) != 1) {
            return Optional.empty();
        }
        return repository.findByTokenHash(tokenHash);
    }

    @Transactional
    public void revokeFamily(String rawToken) {
        repository.findByTokenHash(SecureTokens.hash(rawToken))
                .ifPresent(token -> repository.revokeFamily(token.getFamilyId(), clock.instant()));
    }
}