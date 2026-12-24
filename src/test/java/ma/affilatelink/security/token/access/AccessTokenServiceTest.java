package ma.affilatelink.security.token.access;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.profil.api.Role;
import ma.affilatelink.security.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class AccessTokenServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLWFmZmlsaWF0ZWxpbmstdGVzdHMtMzJi";
    private static final Duration TTL = Duration.ofMinutes(15);
    private static final ProfileCredentials ADVERTISER =
            new ProfileCredentials(7L, "adv@test.com", "hash", Role.ADVERTISER, true, 2);

    private AccessTokenService service;
    private NimbusJwtDecoder decoder;
    private Instant now;

    @BeforeEach
    void setUp() {
        SecretKey key = new SecretKeySpec(Base64.getDecoder().decode(SECRET), "HmacSHA256");
        now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        service = new AccessTokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                new JwtProperties(SECRET, TTL, Duration.ofDays(7)),
                Clock.fixed(now, ZoneOffset.UTC));

        decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), new AccessTokenTypeValidator()));
    }

    @Test
    void issuedTokenIsAcceptedAndCarriesExpectedClaims() {
        Jwt jwt = decoder.decode(service.issue(ADVERTISER).value());

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString(TokenClaims.ROLE)).isEqualTo("ADVERTISER");
        assertThat(((Number) jwt.getClaim(TokenClaims.VERSION)).intValue()).isEqualTo(2);
        assertThat(jwt.getClaimAsString(TokenClaims.TYPE)).isEqualTo("access");
    }

    @Test
    void tokenExpiresAfterFifteenMinutes() {
        IssuedAccessToken issued = service.issue(ADVERTISER);
        Jwt jwt = decoder.decode(issued.value());

        assertThat(jwt.getIssuedAt()).isEqualTo(now);
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(TTL);
        assertThat(issued.expiresInSeconds()).isEqualTo(900);
    }

    @Test
    void tokenContainsNoPersonalData() {
        Jwt jwt = decoder.decode(service.issue(ADVERTISER).value());

        assertThat(jwt.getClaims()).containsOnlyKeys("sub", "role", "ver", "type", "iat", "exp");
        assertThat(jwt.getClaims().values()).doesNotContain("adv@test.com");
    }

    @Test
    void toStringNeverExposesTheToken() {
        IssuedAccessToken issued = service.issue(ADVERTISER);

        assertThat(issued.toString()).doesNotContain(issued.value());
    }
}