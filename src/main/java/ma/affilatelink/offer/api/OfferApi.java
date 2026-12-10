package ma.affilatelink.offer.api;

import java.util.List;
import java.util.Collection;
import ma.affilatelink.offer.entities.Campaign;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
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

    @Transactional(readOnly = true)
    public Page<CampaignSummary> findCampaignsByAdvertiser(Long advertiserId, Pageable pageable) {
        return campaignRepository.findByOffer_AdvertiserId(advertiserId, pageable).map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public List<CampaignSummary> findCampaignSummaries(Collection<Long> campaignIds) {
        return campaignRepository.findAllById(campaignIds).stream().map(this::toSummary).toList();
    }

    private CampaignSummary toSummary(Campaign campaign) {
        return new CampaignSummary(campaign.getId(), campaign.getName(), campaign.getOffer().getTitle(),
                campaign.getPayoutModel().name(), campaign.getStatus().name());
    }
}
