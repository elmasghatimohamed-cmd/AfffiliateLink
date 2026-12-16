package ma.affilatelink.security.token;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ApiTokenService {

    private static final String PREFIX = "afl_";
    private static final int TOKEN_BYTES = 32;

    private final ApiTokenRepository repository;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public CreatedApiTokenResponse create(Long advertiserId, CreateApiTokenRequest request) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant now = clock.instant();
        ApiToken saved = repository.save(new ApiToken(advertiserId, request.name(),
                RefreshTokenService.hash(rawToken), now, request.lifetime().expiresAt(now)));

        return new CreatedApiTokenResponse(saved.getId(), saved.getName(), rawToken, saved.getExpiresAt());
    }

    @Transactional(readOnly = true)
    public List<ApiTokenResponse> list(Long advertiserId) {
        return repository.findByAdvertiserIdOrderByCreatedAtDesc(advertiserId).stream()
                .map(ApiTokenResponse::from)
                .toList();
    }

    @Transactional
    public void revoke(Long advertiserId, Long tokenId) {
        repository.findByIdAndAdvertiserId(tokenId, advertiserId)
                .orElseThrow(() -> new NoSuchElementException("API token not found"))
                .revoke(clock.instant());
    }
}
