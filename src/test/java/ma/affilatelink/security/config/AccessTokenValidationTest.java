package ma.affilatelink.security.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.profil.api.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SEC-US03-1 : le JwtDecoder n'accepte que des access tokens HS256 valides, non expirés,
 * signés avec la clé de l'application.
 */
class AccessTokenValidationTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLWFmZmlsaWF0ZWxpbmstdGVzdHMtMzJi";
    private static final String OTHER_SECRET = "YW5vdGhlci1zZWNyZXQtd2l0aC1hdC1sZWFzdC0yNTYtYml0cyE=";
    private static final Duration TTL = Duration.ofMinutes(15);

    private JwtDecoder decoder;
    private ProfileApi profileApi;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(SECRET, TTL, Duration.ofDays(7));
        profileApi = mock(ProfileApi.class);
        accountIs(true, 0);
        decoder = new SecurityConfig(properties).jwtDecoder(profileApi);
    }

    private void accountIs(boolean active, int tokenVersion) {
        when(profileApi.findCredentialsById(42L)).thenReturn(Optional.of(
                new ProfileCredentials(42L, "a@test.local", "unused", Role.ADVERTISER, active, tokenVersion)));
    }

    @Test
    void tokenOfASuspendedAccountIsRejected() {
        accountIs(false, 1);
        String token = sign(SECRET, claims("access", Instant.now()));

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("no longer valid");
    }

    @Test
    void tokenIssuedBeforeASuspensionStaysRejectedAfterReactivation() {
        accountIs(true, 1);   // suspendu (version 0 -> 1) puis réactivé
        String token = sign(SECRET, claims("access", Instant.now()));   // ver = 0

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("no longer valid");
    }

    @Test
    void validAccessTokenIsAccepted() {
        String token = sign(SECRET, claims("access", Instant.now()));

        Jwt jwt = decoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADVERTISER");
    }

    @Test
    void expiredAccessTokenIsRejected() {
        Instant issuedLongAgo = Instant.now().minus(Duration.ofHours(1));
        String token = sign(SECRET, claims("access", issuedLongAgo));

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = sign(SECRET, claims("access", Instant.now()));
        String[] parts = token.split("\\.");
        String forgedPayload = base64Url(
                new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                        .replace("ADVERTISER", "ADMIN"));
        String tampered = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = sign(OTHER_SECRET, claims("access", Instant.now()));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void unsignedTokenWithAlgNoneIsRejected() {
        long now = Instant.now().getEpochSecond();
        String header = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}");
        String payload = base64Url("{\"sub\":\"42\",\"role\":\"ADMIN\",\"type\":\"access\",\"ver\":0,"
                + "\"iat\":" + now + ",\"exp\":" + (now + 900) + "}");
        String unsigned = header + "." + payload + ".";

        assertThatThrownBy(() -> decoder.decode(unsigned)).isInstanceOf(JwtException.class);
    }

    @Test
    void refreshTypeTokenIsRejected() {
        String token = sign(SECRET, claims("refresh", Instant.now()));

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("not an access token");
    }

    @Test
    void tokenWithoutTypeIsRejected() {
        String token = sign(SECRET, claims(null, Instant.now()));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    private static JwtClaimsSet claims(String type, Instant issuedAt) {
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .subject("42")
                .claim("role", "ADVERTISER")
                .claim("ver", 0)
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(TTL));
        if (type != null) {
            builder.claim("type", type);
        }
        return builder.build();
    }

    private static String sign(String base64Secret, JwtClaimsSet claims) {
        SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(base64Secret), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static String base64Url(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
