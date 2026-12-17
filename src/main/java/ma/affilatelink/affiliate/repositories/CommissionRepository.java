package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.repositories.projection.GroupRejectedCommission;
import ma.affilatelink.affiliate.repositories.projection.GroupAmountByStatus;
import java.util.List;
import ma.affilatelink.affiliate.entities.Commission;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CommissionRepository extends JpaRepository<Commission, Long> {

    boolean existsByClick_Id(UUID clickId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.id = :id")
    Optional<Commission> findByIdForUpdate(@Param("id") Long id);

    @Query("select c.click.participation.id as groupId, c.status as status, sum(c.amount) as total "
            + "from Commission c where c.click.participation.id in :ids "
            + "group by c.click.participation.id, c.status")
    List<GroupAmountByStatus> sumByParticipationIds(@Param("ids") List<Long> ids);

    @Query("select c.campaignId as groupId, c.status as status, sum(c.amount) as total "
            + "from Commission c where c.campaignId in :ids group by c.campaignId, c.status")
    List<GroupAmountByStatus> sumByCampaignIds(@Param("ids") List<Long> ids);

    @Query("select c.click.participation.id as groupId, c.id as commissionId, c.amount as amount, "
            + "c.rejectionReason as reason from Commission c "
            + "where c.status = ma.affilatelink.affiliate.enums.CommissionStatus.REFUSEE "
            + "and c.click.participation.id in :ids order by c.id")
    List<GroupRejectedCommission> findRejectedByParticipationIds(@Param("ids") List<Long> ids);

    @Query("select c.campaignId as groupId, c.id as commissionId, c.amount as amount, "
            + "c.rejectionReason as reason from Commission c "
            + "where c.status = ma.affilatelink.affiliate.enums.CommissionStatus.REFUSEE "
            + "and c.campaignId in :ids order by c.id")
    List<GroupRejectedCommission> findRejectedByCampaignIds(@Param("ids") List<Long> ids);
}
