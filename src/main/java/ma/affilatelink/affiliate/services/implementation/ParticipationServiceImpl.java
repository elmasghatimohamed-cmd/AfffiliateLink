package ma.affilatelink.affiliate.services.implementation;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.ParticipationResponse;
import ma.affilatelink.affiliate.entities.Participation;
import ma.affilatelink.affiliate.repositories.CampaignBudgetRepository;
import ma.affilatelink.affiliate.repositories.ParticipationRepository;
import ma.affilatelink.affiliate.services.ParticipationService;
import ma.affilatelink.common.exceptions.InvalidCampaignStatusException;
import ma.affilatelink.common.exceptions.InvalidProfileStatusException;
import ma.affilatelink.common.exceptions.ParticipationAlreadyExistsException;
import ma.affilatelink.offer.api.CampaignInfo;
import ma.affilatelink.offer.api.OfferApi;
import ma.affilatelink.profil.api.ProfileApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipationServiceImpl implements ParticipationService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int CODE_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ParticipationRepository participationRepository;
    private final CampaignBudgetRepository campaignBudgetRepository;
    private final ProfileApi profileApi;
    private final OfferApi offerApi;

    @Override
    @Transactional
    public ParticipationResponse join(Long publisherId, Long campaignId) {
        CampaignInfo campaign = offerApi.findCampaign(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"));

        if (!profileApi.isPublisherActive(publisherId)) {
            throw new InvalidProfileStatusException("Only an active publisher can join a campaign");
        }
        if (!campaign.active()) {
            throw new InvalidCampaignStatusException("Only an active campaign can be joined");
        }
        if (participationRepository.existsByPublisherIdAndCampaignId(publisherId, campaignId)) {
            throw new ParticipationAlreadyExistsException();
        }

        campaignBudgetRepository.createIfAbsent(campaignId, campaign.budget());

        Participation participation = participationRepository.save(
                new Participation(publisherId, campaignId, generateLinkCode()));

        log.info("Publisher joined campaign (participationId={}, publisherId={}, campaignId={})",
                participation.getId(), publisherId, campaignId);

        return new ParticipationResponse(
                participation.getId(),
                campaignId,
                participation.getLinkCode(),
                "/r/" + participation.getLinkCode());
    }

    private String generateLinkCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
