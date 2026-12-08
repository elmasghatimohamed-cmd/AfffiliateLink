package ma.affilatelink.affiliate.repositories;

import ma.affilatelink.affiliate.entities.CampaignBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface CampaignBudgetRepository extends JpaRepository<CampaignBudget, Long> {

    @Modifying
    @Query(value = """
            INSERT INTO campaign_budget (campaign_id, total_amount, committed_amount)
            VALUES (:campaignId, :total, 0)
            ON CONFLICT (campaign_id) DO NOTHING
            """, nativeQuery = true)
    void createIfAbsent(@Param("campaignId") Long campaignId, @Param("total") BigDecimal total);
}
