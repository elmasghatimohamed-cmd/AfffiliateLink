package ma.affilatelink.affiliate.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import ma.affilatelink.affiliate.entities.Participation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    Optional<Participation> findByLinkCode(String linkCode);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);

    @Modifying
    @Query("update Participation p set p.active = false where p.campaignId = :campaignId and p.active = true")
    int deactivateByCampaignId(@Param("campaignId") Long campaignId);
}
