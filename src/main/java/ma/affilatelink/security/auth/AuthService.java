package ma.affilatelink.security.auth;

import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.common.exceptions.AccountNotActiveException;
import ma.affilatelink.common.exceptions.InvalidCredentialsException;
import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.security.auth.dto.LoginRequest;
import ma.affilatelink.security.auth.dto.LoginResponse;
import ma.affilatelink.security.token.AccessTokenService;
import ma.affilatelink.security.token.IssuedAccessToken;
import ma.affilatelink.security.token.IssuedRefreshToken;
import ma.affilatelink.security.token.RefreshTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class AuthService {

    private final ProfileApi profileApi;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenService refreshTokenService;
    private final String dummyHash;

    public AuthService(ProfileApi profileApi,
                       PasswordEncoder passwordEncoder,
                       AccessTokenService accessTokenService,
                       RefreshTokenService refreshTokenService) {
        this.profileApi = profileApi;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenService = accessTokenService;
        this.refreshTokenService = refreshTokenService;
        this.dummyHash = passwordEncoder.encode("timing-equalizer-not-a-real-password");
    }

    public LoginResponse login(LoginRequest request) {
        Optional<ProfileCredentials> found = profileApi.findCredentials(request.email());

        String hash = found.map(ProfileCredentials::passwordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        if (found.isEmpty() || !passwordMatches) {
            found.ifPresentOrElse(
                    account -> log.info("Login failed: bad credentials (profileId={})", account.id()),
                    () -> log.info("Login failed: bad credentials (unknown account)"));
            throw new InvalidCredentialsException();
        }

        ProfileCredentials account = found.get();
        if (!account.active()) {
            log.info("Login refused: account not active (profileId={})", account.id());
            throw new AccountNotActiveException();
        }

        IssuedAccessToken access = accessTokenService.issue(account);
        IssuedRefreshToken refresh = refreshTokenService.issueNewFamily(account.id());
        log.info("Login succeeded (profileId={}, familyId={})", account.id(), refresh.familyId());

        return LoginResponse.bearer(access.value(), refresh.value(), access.expiresInSeconds());
    }
}
