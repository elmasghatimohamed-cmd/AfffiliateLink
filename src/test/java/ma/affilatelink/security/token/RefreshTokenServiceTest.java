package ma.affilatelink.security.token;

import ma.affilatelink.security.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLWFmZmlsaWF0ZWxpbmstdGVzdHMtMzJi";

    private RefreshTokenRepository repository;
    private RefreshTokenService service;
    private Instant now;

    @BeforeEach
    void setUp() {
        repository = mock(RefreshTokenRepository.class);
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        service = new RefreshTokenService(
                repository,
                new JwtProperties(SECRET, Duration.ofMinutes(15), Duration.ofDays(7)),
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void storesOnlyTheSha256HashOfTheToken() {
        IssuedRefreshToken issued = service.issueNewFamily(42L);

        RefreshToken stored = captureSaved();
        assertThat(stored.getTokenHash()).isEqualTo(RefreshTokenService.hash(issued.value()));
        assertThat(stored.getTokenHash()).isNotEqualTo(issued.value()).hasSize(64);
        assertThat(stored.getProfileId()).isEqualTo(42L);
    }

    @Test
    void tokenExpiresAfterSevenDays() {
        IssuedRefreshToken issued = service.issueNewFamily(42L);

        RefreshToken stored = captureSaved();
        assertThat(stored.getCreatedAt()).isEqualTo(now);
        assertThat(stored.getExpiresAt()).isEqualTo(now.plus(Duration.ofDays(7)));
        assertThat(issued.expiresAt()).isEqualTo(stored.getExpiresAt());
    }

    @Test
    void tokensAreRandomUrlSafeAndUnique() {
        String first = service.issueNewFamily(42L).value();
        String second = service.issueNewFamily(42L).value();

        assertThat(first).matches("^[A-Za-z0-9_-]{43}$");   // 32 octets en Base64url
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void issueKeepsTheGivenFamilyAndNewFamilyCreatesOne() {
        UUID family = UUID.randomUUID();

        assertThat(service.issue(42L, family).familyId()).isEqualTo(family);
        assertThat(service.issueNewFamily(42L).familyId()).isNotNull().isNotEqualTo(family);
    }

    @Test
    void toStringNeverExposesTheToken() {
        IssuedRefreshToken issued = service.issueNewFamily(42L);

        assertThat(issued.toString()).doesNotContain(issued.value());
    }

    private RefreshToken captureSaved() {
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository, atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void consumeRevokesAnActiveToken() {
        RefreshToken token = new RefreshToken(42L, RefreshTokenService.hash("raw"), UUID.randomUUID(),
                now, now.plus(Duration.ofDays(7)));
        when(repository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));

        assertThat(service.consume("raw")).contains(token);
        assertThat(token.getRevokedAt()).isEqualTo(now);
    }

    @Test
    void consumeRefusesExpiredRevokedOrUnknownTokens() {
        RefreshToken expired = new RefreshToken(42L, "h1", UUID.randomUUID(),
                now.minus(Duration.ofDays(8)), now.minus(Duration.ofDays(1)));
        RefreshToken revoked = new RefreshToken(42L, "h2", UUID.randomUUID(), now, now.plus(Duration.ofDays(7)));
        revoked.revoke(now);
        when(repository.findByTokenHash(RefreshTokenService.hash("expired"))).thenReturn(Optional.of(expired));
        when(repository.findByTokenHash(RefreshTokenService.hash("revoked"))).thenReturn(Optional.of(revoked));
        when(repository.findByTokenHash(RefreshTokenService.hash("unknown"))).thenReturn(Optional.empty());

        assertThat(service.consume("expired")).isEmpty();
        assertThat(service.consume("revoked")).isEmpty();
        assertThat(service.consume("unknown")).isEmpty();
    }

    @Test
    void revokeFamilyRevokesTheWholeSession() {
        UUID family = UUID.randomUUID();
        RefreshToken token = new RefreshToken(42L, RefreshTokenService.hash("raw"), family,
                now, now.plus(Duration.ofDays(7)));
        when(repository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));

        service.revokeFamily("raw");

        verify(repository).revokeFamily(family, now);
    }

    @Test
    void revokeFamilyIgnoresUnknownToken() {
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        service.revokeFamily("unknown");

        verify(repository, never()).revokeFamily(any(), any());
    }
}
