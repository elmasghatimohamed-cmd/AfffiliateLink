package ma.affilatelink.affiliate.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import ma.affilatelink.affiliate.entities.Participation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    Optional<Participation> findByLinkCode(String linkCode);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);
}
