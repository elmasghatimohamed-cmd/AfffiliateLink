package ma.affilatelink.affiliate.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import ma.affilatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "commission")
public class Commission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "click_id", nullable = false)
    private Click click;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversion_id")
    private Conversion conversion;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CommissionStatus status = CommissionStatus.EN_ATTENTE;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Commission(Long campaignId, Click click, Conversion conversion, BigDecimal amount) {
        this.campaignId = campaignId;
        this.click = click;
        this.conversion = conversion;
        this.amount = amount;
    }

    public boolean isPending() {
        return status == CommissionStatus.EN_ATTENTE;
    }

    public void validate() {
        status = CommissionStatus.VALIDEE;
    }

    public void reject(String reason) {
        status = CommissionStatus.REFUSEE;
        rejectionReason = reason;
    }
}
