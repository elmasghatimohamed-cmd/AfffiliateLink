package ma.affilatelink.security.token.access;

import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.profil.api.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountStateValidatorTest {

    private ProfileApi profileApi;
    private AccountStateValidator validator;

    @BeforeEach
    void setUp() {
        profileApi = mock(ProfileApi.class);
        validator = new AccountStateValidator(profileApi);
    }

    @Test
    void activeAccountWithCurrentVersionIsAccepted() {
        account(true, 2);

        assertThat(validator.validate(jwt("42", 2)).hasErrors()).isFalse();
    }

    @Test
    void suspendedAccountIsRefused() {
        account(false, 3);

        assertThat(validator.validate(jwt("42", 3)).hasErrors()).isTrue();
    }

    @Test
    void tokenFromBeforeASuspensionIsRefusedEvenAfterReactivation() {
        account(true, 3);

        assertThat(validator.validate(jwt("42", 2)).hasErrors()).isTrue();
    }

    @Test
    void unknownAccountIsRefused() {
        when(profileApi.findCredentialsById(42L)).thenReturn(Optional.empty());

        assertThat(validator.validate(jwt("42", 0)).hasErrors()).isTrue();
    }

    @Test
    void tokenWithoutVersionOrNumericSubjectIsRefused() {
        account(true, 0);

        assertThat(validator.validate(jwt("42", null)).hasErrors()).isTrue();
        assertThat(validator.validate(jwt("not-a-number", 0)).hasErrors()).isTrue();
    }

    private void account(boolean active, int tokenVersion) {
        when(profileApi.findCredentialsById(42L)).thenReturn(Optional.of(
                new ProfileCredentials(42L, "a@test.local", "unused", Role.ADVERTISER, active, tokenVersion)));
    }

    private static Jwt jwt(String subject, Integer version) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject(subject)
                .claim(TokenClaims.TYPE, TokenClaims.ACCESS_TYPE)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900));
        if (version != null) {
            builder.claim(TokenClaims.VERSION, version);
        }
        return builder.build();
    }
}
