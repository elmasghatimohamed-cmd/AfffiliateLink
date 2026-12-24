package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.repositories.projection.GroupCount;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import ma.affilatelink.affiliate.entities.Conversion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    @EntityGraph(attributePaths = "click")
    Optional<Conversion> findByAdvertiserIdAndOrderId(Long advertiserId, String orderId);

    @Query("select c.click.participation.id as groupId, count(c) as total "
            + "from Conversion c where c.click.participation.id in :ids group by c.click.participation.id")
    List<GroupCount> countByParticipationIds(@Param("ids") List<Long> ids);

    @Query("select c.click.participation.campaignId as groupId, count(c) as total "
            + "from Conversion c where c.click.participation.campaignId in :ids group by c.click.participation.campaignId")
    List<GroupCount> countByCampaignIds(@Param("ids") List<Long> ids);
}
