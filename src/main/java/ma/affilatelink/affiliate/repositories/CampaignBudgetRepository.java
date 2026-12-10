package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.CampaignBudget;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface CampaignBudgetRepository extends JpaRepository<CampaignBudget, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM CampaignBudget b WHERE b.campaignId = :campaignId")
    Optional<CampaignBudget> findByIdForUpdate(@Param("campaignId") Long campaignId);

    @Modifying
    @Query(value = """
            INSERT INTO campaign_budget (campaign_id, total_amount, committed_amount)
            VALUES (:campaignId, :total, 0)
            ON CONFLICT (campaign_id) DO NOTHING
            """, nativeQuery = true)
    void createIfAbsent(@Param("campaignId") Long campaignId, @Param("total") BigDecimal total);
}
