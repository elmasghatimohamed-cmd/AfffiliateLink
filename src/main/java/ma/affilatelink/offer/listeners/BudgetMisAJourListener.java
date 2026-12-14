package ma.affilatelink.offer.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.offer.api.BudgetMisAJour;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.repositories.CampaignRepository;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetMisAJourListener {

    private final CampaignRepository campaignRepository;

    @ApplicationModuleListener
    public void on(BudgetMisAJour event) {
        if (event.remainingBudget().compareTo(BigDecimal.ZERO) > 0) {
            return;
        }

        campaignRepository.findById(event.campaignId())
                .filter(campaign -> campaign.getStatus() == CampaignStatus.ACTIVE)
                .ifPresent(campaign -> {
                    campaign.setStatus(CampaignStatus.PAUSED);
                    campaignRepository.save(campaign);
                    log.info("Campaign ID: {} paused because its budget is exhausted", campaign.getId());
                });
    }
}
