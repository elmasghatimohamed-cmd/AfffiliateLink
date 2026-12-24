package ma.affilatelink.security.token.access;

import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.profil.api.ProfileCredentials;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

@Slf4j
public final class AccountStateValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOKED = new OAuth2Error(
            OAuth2ErrorCodes.INVALID_TOKEN,
            "The token is no longer valid for this account",
            null
    );

    private final ProfileApi profileApi;

    public AccountStateValidator(ProfileApi profileApi) {
        this.profileApi = profileApi;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Optional<Long> profileId = parseSubject(jwt.getSubject());
        Object version = jwt.getClaim(TokenClaims.VERSION);
        if (profileId.isEmpty() || !(version instanceof Number tokenVersion)) {
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }

        boolean valid = profileApi.findCredentialsById(profileId.get())
                .filter(ProfileCredentials::active)
                .filter(account -> account.tokenVersion() == tokenVersion.intValue())
                .isPresent();

        if (!valid) {
            log.info("Access token refused: account not active or token version outdated (profileId={})",
                    profileId.get());
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static Optional<Long> parseSubject(String subject) {
        try {
            return Optional.of(Long.valueOf(subject));
        } catch (NumberFormatException | NullPointerException e) {
            return Optional.empty();
        }
    }
}
