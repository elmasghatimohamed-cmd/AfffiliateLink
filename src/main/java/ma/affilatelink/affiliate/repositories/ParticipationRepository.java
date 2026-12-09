package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.Participation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    Optional<Participation> findByLinkCode(String linkCode);
}
