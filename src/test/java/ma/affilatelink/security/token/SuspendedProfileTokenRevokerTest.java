package ma.affilatelink.security.token;

import ma.affilatelink.security.token.apitoken.ApiTokenRepository;
import ma.affilatelink.security.token.refresh.RefreshTokenRepository;

import ma.affilatelink.profil.events.ProfileSuspended;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SuspendedProfileTokenRevokerTest {

    @Test
    void suspensionRevokesEveryTokenOfTheProfile() {
        Instant now = Instant.parse("2026-12-04T10:00:00Z");
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        ApiTokenRepository apiTokenRepository = mock(ApiTokenRepository.class);
        SuspendedProfileTokenRevoker revoker =
                new SuspendedProfileTokenRevoker(repository, apiTokenRepository, Clock.fixed(now, ZoneOffset.UTC));

        revoker.on(new ProfileSuspended(42L));

        verify(repository).revokeAllForProfile(42L, now);
        verify(apiTokenRepository).revokeAllForAdvertiser(42L, now);
    }
}
