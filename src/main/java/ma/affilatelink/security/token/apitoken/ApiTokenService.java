package ma.affilatelink.security.token.apitoken;

import ma.affilatelink.security.token.apitoken.dto.ApiTokenResponse;
import ma.affilatelink.security.token.apitoken.dto.CreateApiTokenRequest;
import ma.affilatelink.security.token.apitoken.dto.CreatedApiTokenResponse;
import ma.affilatelink.security.token.SecureTokens;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiTokenService {

    private static final String PREFIX = "afl_";

    private final ApiTokenRepository repository;
    private final Clock clock;

    @Transactional
    public CreatedApiTokenResponse create(Long advertiserId, CreateApiTokenRequest request) {
        String rawToken = PREFIX + SecureTokens.generate();

        Instant now = clock.instant();
        ApiToken saved = repository.save(new ApiToken(advertiserId, request.name(),
                SecureTokens.hash(rawToken), now, request.lifetime().expiresAt(now)));

        log.info("API token created (tokenId={}, advertiserId={}, expiresAt={})",
                saved.getId(), advertiserId, saved.getExpiresAt());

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
        log.info("API token revoked (tokenId={}, advertiserId={})", tokenId, advertiserId);
    }
}
