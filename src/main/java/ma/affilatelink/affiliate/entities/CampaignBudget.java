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

    public BigDecimal remaining() {
        return totalAmount.subtract(committedAmount);
    }

    public boolean tryCommit(BigDecimal amount) {
        if (remaining().compareTo(amount) < 0) {
            return false;
        }
        committedAmount = committedAmount.add(amount);
        return true;
    }

    public void release(BigDecimal amount) {
        committedAmount = committedAmount.subtract(amount).max(BigDecimal.ZERO);
    }
}
