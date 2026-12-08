package ma.affilatelink.offer.api;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.offer.dto.CampaignResponse;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.services.CampaignService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OfferApi {

    private final CampaignService campaignService;


    public Optional<CampaignInfo> findCampaign(Long campaignId) {
        return campaignService.getCampaign(campaignId)
                .map(c -> new CampaignInfo(c.id(), c.status() == CampaignStatus.ACTIVE, c.budget()));
    }
}