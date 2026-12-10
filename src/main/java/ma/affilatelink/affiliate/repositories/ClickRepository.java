package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.repositories.projection.GroupBillableCount;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import ma.affilatelink.affiliate.entities.Click;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ClickRepository extends JpaRepository<Click, UUID> {

    @EntityGraph(attributePaths = "participation")
    Optional<Click> findWithParticipationById(UUID id);

    boolean existsByParticipation_IdAndIpHashAndBillableTrueAndCreatedAtAfter(
            Long participationId, String ipHash, LocalDateTime since);

    @Query("select c.participation.id as groupId, c.billable as billable, count(c) as total "
            + "from Click c where c.participation.id in :ids group by c.participation.id, c.billable")
    List<GroupBillableCount> countByParticipationIds(@Param("ids") List<Long> ids);

    @Query("select c.participation.campaignId as groupId, c.billable as billable, count(c) as total "
            + "from Click c where c.participation.campaignId in :ids group by c.participation.campaignId, c.billable")
    List<GroupBillableCount> countByCampaignIds(@Param("ids") List<Long> ids);
}
