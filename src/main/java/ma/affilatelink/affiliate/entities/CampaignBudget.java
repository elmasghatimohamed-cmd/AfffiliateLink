package ma.affilatelink.affiliate.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "campaign_budget")
public class CampaignBudget {

    @Id
    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "committed_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal committedAmount = BigDecimal.ZERO;
}
