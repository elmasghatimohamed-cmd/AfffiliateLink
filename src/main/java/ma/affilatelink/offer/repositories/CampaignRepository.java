
package ma.affilatelink.offer.repositories;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import ma.affilatelink.offer.entities.Campaign;
import ma.affilatelink.offer.enums.CampaignStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    List<Campaign> findByStatus(CampaignStatus status);

    Optional<Campaign> findByOffer_IdAndStatus(
            Long offerId,
            CampaignStatus status
    );

    List<Campaign> findByOffer_AdvertiserId(Long advertiserId);

    List<Campaign> findByOffer_AdvertiserIdAndStatus(
            Long advertiserId,
            CampaignStatus status
    );

    @EntityGraph(attributePaths = "offer")
    Page<Campaign> findByOffer_AdvertiserId(Long advertiserId, Pageable pageable);
}
