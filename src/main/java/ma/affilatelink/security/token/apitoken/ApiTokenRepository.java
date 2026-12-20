package ma.affilatelink.security.token.apitoken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ApiTokenRepository extends JpaRepository<ApiToken, Long> {

    Optional<ApiToken> findByTokenHash(String tokenHash);

    List<ApiToken> findByAdvertiserIdOrderByCreatedAtDesc(Long advertiserId);

    Optional<ApiToken> findByIdAndAdvertiserId(Long id, Long advertiserId);

    @Modifying
    @Query("update ApiToken t set t.revokedAt = :now where t.advertiserId = :advertiserId and t.revokedAt is null")
    int revokeAllForAdvertiser(@Param("advertiserId") Long advertiserId, @Param("now") Instant now);
}
