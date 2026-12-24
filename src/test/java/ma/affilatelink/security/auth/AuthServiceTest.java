package ma.affilatelink.security.auth;

import ma.affilatelink.common.exceptions.AccountNotActiveException;
import ma.affilatelink.common.exceptions.InvalidCredentialsException;
import ma.affilatelink.common.exceptions.InvalidRefreshTokenException;
import ma.affilatelink.profil.api.ProfileApi;
import ma.affilatelink.profil.api.ProfileCredentials;
import ma.affilatelink.profil.api.Role;
import ma.affilatelink.security.auth.dto.LoginRequest;
import ma.affilatelink.security.auth.dto.LoginResponse;
import ma.affilatelink.security.auth.dto.RefreshTokenRequest;
import ma.affilatelink.security.token.access.AccessTokenService;
import ma.affilatelink.security.token.access.IssuedAccessToken;
import ma.affilatelink.security.token.refresh.IssuedRefreshToken;
import ma.affilatelink.security.token.refresh.RefreshToken;
import ma.affilatelink.security.token.refresh.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "pub@test.local";
    private static final String PASSWORD = "Secret123!";
    private static final String HASH = "$2a$10$storedHash";

    @Mock private ProfileApi profileApi;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AccessTokenService accessTokenService;
    @Mock private RefreshTokenService refreshTokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-hash");
        authService = new AuthService(profileApi, passwordEncoder, accessTokenService, refreshTokenService);
    }

    private ProfileCredentials account(Role role, boolean active) {
        return new ProfileCredentials(7L, EMAIL, HASH, role, active, 0);
    }

    @Test
    void activeAccountWithRightPasswordGetsBearerTokens() {
        ProfileCredentials account = account(Role.PUBLISHER, true);
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.of(account));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(accessTokenService.issue(account)).thenReturn(new IssuedAccessToken("access", 900));
        when(refreshTokenService.issueNewFamily(7L))
                .thenReturn(new IssuedRefreshToken("refresh", UUID.randomUUID(), Instant.now()));

        LoginResponse response = authService.login(new LoginRequest(EMAIL, PASSWORD));

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(900);
    }

    @Test
    void adminCanLogIn() {
        ProfileCredentials admin = account(Role.ADMIN, true);
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
        when(accessTokenService.issue(admin)).thenReturn(new IssuedAccessToken("access", 900));
        when(refreshTokenService.issueNewFamily(7L))
                .thenReturn(new IssuedRefreshToken("refresh", UUID.randomUUID(), Instant.now()));

        assertThat(authService.login(new LoginRequest(EMAIL, PASSWORD)).accessToken()).isEqualTo("access");
    }

    @Test
    void unknownEmailIsRejectedButPasswordIsStillChecked() {
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
        verify(passwordEncoder).matches(PASSWORD, "dummy-hash");
        verify(accessTokenService, never()).issue(any());
    }

    @Test
    void wrongPasswordIsRejectedWithSameMessage() {
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.of(account(Role.PUBLISHER, true)));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
        verify(refreshTokenService, never()).issueNewFamily(anyLong());
    }

    @Test
    void inactiveAccountWithRightPasswordIsForbidden() {
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.of(account(Role.PUBLISHER, false)));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(AccountNotActiveException.class)
                .hasMessage("Account is not active");
        verify(accessTokenService, never()).issue(any());
    }

    @Test
    void inactiveAccountWithWrongPasswordDoesNotRevealItsStatus() {
        when(profileApi.findCredentials(EMAIL)).thenReturn(Optional.of(account(Role.PUBLISHER, false)));
        when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void refreshWithValidTokenReturnsNewPairInSameFamily() {
        UUID family = UUID.randomUUID();
        RefreshToken current = new RefreshToken(7L, "hash", family, Instant.now(), Instant.now().plusSeconds(3600));
        ProfileCredentials account = account(Role.PUBLISHER, true);
        when(refreshTokenService.consume("old-refresh")).thenReturn(Optional.of(current));
        when(profileApi.findCredentialsById(7L)).thenReturn(Optional.of(account));
        when(accessTokenService.issue(account)).thenReturn(new IssuedAccessToken("new-access", 900));
        when(refreshTokenService.issue(7L, family))
                .thenReturn(new IssuedRefreshToken("new-refresh", family, Instant.now()));

        LoginResponse response = authService.refresh(new RefreshTokenRequest("old-refresh"));

        assertThat(response.accessToken()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isEqualTo("new-refresh");
        assertThat(response.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void refreshWithUnknownExpiredOrRevokedTokenIsRejected() {
        when(refreshTokenService.consume("bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("bad")))
                .isInstanceOf(InvalidRefreshTokenException.class)
                .hasMessage("Invalid refresh token");
        verify(accessTokenService, never()).issue(any());
    }

    @Test
    void refreshForInactiveAccountIsForbidden() {
        RefreshToken current = new RefreshToken(7L, "hash", UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(3600));
        when(refreshTokenService.consume("old-refresh")).thenReturn(Optional.of(current));
        when(profileApi.findCredentialsById(7L)).thenReturn(Optional.of(account(Role.PUBLISHER, false)));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("old-refresh")))
                .isInstanceOf(AccountNotActiveException.class);
        verify(refreshTokenService, never()).issue(anyLong(), any());
    }

    @Test
    void logoutRevokesTheSession() {
        authService.logout(new RefreshTokenRequest("raw"));

        verify(refreshTokenService).revokeFamily("raw");
    }
}
