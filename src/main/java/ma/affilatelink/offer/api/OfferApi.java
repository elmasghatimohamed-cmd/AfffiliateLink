package ma.affilatelink.offer.api;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.offer.dto.CampaignResponse;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.repositories.CampaignRepository;
import ma.affilatelink.offer.services.CampaignService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OfferApi {

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;


    public Optional<CampaignInfo> findCampaign(Long campaignId) {
        return campaignService.getCampaign(campaignId)
                .map(c -> new CampaignInfo(c.id(), c.status() == CampaignStatus.ACTIVE, c.budget()));
    }

    @Transactional(readOnly = true)
    public Optional<CampaignTerms> findCampaignTerms(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .map(campaign -> new CampaignTerms(
                        campaign.getId(),
                        campaign.getOffer().getAdvertiserId(),
                        campaign.getPayoutModel().name(),
                        campaign.getPayoutValue()));
    }

    @Transactional(readOnly = true)
    public Optional<String> findDestinationUrl(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .map(campaign -> campaign.getOffer().getLandingUrl());
    }
}