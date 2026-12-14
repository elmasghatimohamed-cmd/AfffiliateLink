package ma.affilatelink.offer.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import lombok.Setter;
import ma.affilatelink.offer.api.CampagneMiseEnPause;
import org.springframework.data.domain.AbstractAggregateRoot;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.enums.PayoutModel;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "campaigns")
public class Campaign extends AbstractAggregateRoot<Campaign> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "budget", nullable = false, precision = 12, scale = 2)
    private BigDecimal budget;

    @Enumerated(EnumType.STRING)
    @Column(name = "payout_model", nullable = false, length = 50)
    private PayoutModel payoutModel;

    @Column(name = "payout_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal payoutValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CampaignStatus status;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false)
    private Offer offer;

    public Campaign(String name,
             LocalDate startDate,
             LocalDate endDate,
             BigDecimal budget,
             PayoutModel payoutModel,
             BigDecimal payoutValue,
             CampaignStatus status,
             Offer offer
    ) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.budget = budget;
        this.payoutModel = payoutModel;
        this.payoutValue = payoutValue;
        this.status = status;
        this.offer = offer;
    }

    public void setStatus(CampaignStatus status) {
        boolean changed = this.status != status;
        this.status = status;
        if (changed && (status == CampaignStatus.PAUSED || status == CampaignStatus.ENDED)) {
            registerEvent(new CampagneMiseEnPause(id, status.name()));
        }
    }
}
