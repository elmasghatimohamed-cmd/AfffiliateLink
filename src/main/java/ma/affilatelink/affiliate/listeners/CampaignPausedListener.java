package ma.affilatelink.affiliate.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.affilatelink.affiliate.repositories.ParticipationRepository;
import ma.affilatelink.offer.api.CampagneMiseEnPause;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CampaignPausedListener {

    private final ParticipationRepository participationRepository;

    @ApplicationModuleListener
    public void on(CampagneMiseEnPause event) {
        int deactivated = participationRepository.deactivateByCampaignId(event.campaignId());
        log.info("Campaign ID: {} is {}: {} participations deactivated",
                event.campaignId(), event.status(), deactivated);
    }
}
