package ma.affilatelink.profil.api;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.profil.enums.ProfileStatus;
import ma.affilatelink.profil.repositories.AdvertiserRepository;
import ma.affilatelink.profil.repositories.ProfileRepository;
import ma.affilatelink.profil.repositories.PublisherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileApi {

    private final AdvertiserRepository advertiserRepository;
    private final ProfileRepository profileRepository;
    private final PublisherRepository publisherRepository;

    @Transactional(readOnly = true)
    public boolean isAdvertiserActive(Long advertiserId) {
        log.debug("Checking active status for advertiser ID: {}", advertiserId);

        boolean active = advertiserRepository.existsByIdAndStatus(
                advertiserId,
                ProfileStatus.ACTIVE
        );

        log.debug(
                "Advertiser ID: {} active status: {}",
                advertiserId,
                active
        );

        return active;
    }

    @Transactional(readOnly = true)
    public boolean isPublisherActive(Long publisherId) {
        return publisherRepository.existsByIdAndStatus(publisherId, ProfileStatus.ACTIVE);
    }


    @Transactional(readOnly = true)
    public Optional<ProfileCredentials> findCredentials(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return profileRepository.findByEmailIgnoreCase(email.trim())
                .map(p -> new ProfileCredentials(p.getId(), p.getEmail(), p.getPasswordHash(),
                        p.getRole(), p.isActive(), p.getTokenVersion()));
    }

    @Transactional(readOnly = true)
    public Optional<ProfileCredentials> findCredentialsById(Long profileId) {
        return profileRepository.findById(profileId)
                .map(p -> new ProfileCredentials(p.getId(), p.getEmail(), p.getPasswordHash(),
                        p.getRole(), p.isActive(), p.getTokenVersion()));
    }
}
