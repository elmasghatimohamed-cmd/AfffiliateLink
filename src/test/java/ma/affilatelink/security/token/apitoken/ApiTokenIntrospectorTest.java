package ma.affilatelink.security.token.apitoken;

import ma.affilatelink.security.token.SecureTokens;

import ma.affilatelink.profil.api.ProfileApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiTokenIntrospectorTest {

    private static final Instant NOW = Instant.parse("2026-12-16T12:00:00Z");
    private static final Long ADVERTISER_ID = 55L;
    private static final String RAW = "afl_test";

    @Mock
    private ApiTokenRepository repository;

    @Mock
    private ProfileApi profileApi;

    private ApiTokenIntrospector introspector;

    @BeforeEach
    void setUp() {
        introspector = new ApiTokenIntrospector(repository, profileApi, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void acceptsValidToken() {
        givenToken(null);
        when(profileApi.isAdvertiserActive(ADVERTISER_ID)).thenReturn(true);

        OAuth2AuthenticatedPrincipal principal = introspector.introspect(RAW);

        assertEquals("55", principal.getName());
        assertEquals(ApiTokenIntrospector.AUTHORITY,
                principal.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void refusesExpiredToken() {
        givenToken(NOW.minusSeconds(1));

        assertThrows(BadOpaqueTokenException.class, () -> introspector.introspect(RAW));
    }

    @Test
    void refusesRevokedToken() {
        givenToken(NOW.plus(1, ChronoUnit.DAYS)).revoke(NOW);

        assertThrows(BadOpaqueTokenException.class, () -> introspector.introspect(RAW));
    }

    @Test
    void refusesTokenOfInactiveAdvertiser() {
        givenToken(null);
        when(profileApi.isAdvertiserActive(ADVERTISER_ID)).thenReturn(false);

        assertThrows(BadOpaqueTokenException.class, () -> introspector.introspect(RAW));
    }

    private ApiToken givenToken(Instant expiresAt) {
        ApiToken token = new ApiToken(ADVERTISER_ID, "test", SecureTokens.hash(RAW),
                NOW.minus(1, ChronoUnit.DAYS), expiresAt);
        when(repository.findByTokenHash(SecureTokens.hash(RAW))).thenReturn(Optional.of(token));
        return token;
    }
}
