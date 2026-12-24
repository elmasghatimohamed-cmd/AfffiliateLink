package ma.affilatelink.security.token;

import ma.affilatelink.security.token.apitoken.ApiTokenRepository;
import ma.affilatelink.security.token.refresh.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.profil.events.ProfileSuspended;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Slf4j
@Component
@RequiredArgsConstructor
class SuspendedProfileTokenRevoker {

    private final RefreshTokenRepository repository;
    private final ApiTokenRepository apiTokenRepository;
    private final Clock clock;

    @EventListener
    @Transactional
    public void on(ProfileSuspended event) {
        int revoked = repository.revokeAllForProfile(event.profileId(), clock.instant());
        apiTokenRepository.revokeAllForAdvertiser(event.profileId(), clock.instant());
        log.info("Refresh tokens revoked after suspension (profileId={}, count={})", event.profileId(), revoked);
    }
}
