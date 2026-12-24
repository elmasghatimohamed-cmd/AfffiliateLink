package ma.affilatelink.offer.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.offer.api.BudgetInsuffisant;
import ma.affilatelink.offer.api.BudgetMisAJour;
import ma.affilatelink.offer.entities.Campaign;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.enums.PayoutModel;
import ma.affilatelink.offer.repositories.CampaignRepository;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetMisAJourListener {

    private final CampaignRepository campaignRepository;
    private final ma.affilatelink.offer.metrics.CampaignMetrics metrics;
    private final io.micrometer.observation.ObservationRegistry observations;

    @ApplicationModuleListener
    public void on(BudgetMisAJour event) {
        campaignRepository.findById(event.campaignId())
                .filter(campaign -> cannotPay(campaign, event.remainingBudget()))
                .ifPresent(this::pause);
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMPLETION)
    public void on(BudgetInsuffisant event) {
        campaignRepository.findById(event.campaignId()).ifPresent(this::pause);
    }

    private boolean cannotPay(Campaign campaign, BigDecimal remaining) {
        if (remaining.signum() <= 0) {
            return true;
        }
        return campaign.getPayoutModel() != PayoutModel.CPA_PERCENT
                && remaining.compareTo(campaign.getPayoutValue()) < 0;
    }

    private void pause(Campaign campaign) {
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            return;
        }
        io.micrometer.observation.Observation.createNotStarted("campagne.pause", observations).observe(() -> {
            campaign.setStatus(CampaignStatus.PAUSED);
            campaignRepository.save(campaign);
        });
        metrics.pause("budget_epuise", 1);
        log.info("Campaign ID: {} paused because its remaining budget cannot pay a commission", campaign.getId());
    }
}
