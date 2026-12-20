package ma.affilatelink.affiliate.services.implementation;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.config.AffiliateRulesProperties;
import ma.affilatelink.affiliate.dto.response.ClickRedirect;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Participation;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.ParticipationRepository;
import ma.affilatelink.affiliate.services.ClickService;
import ma.affilatelink.affiliate.util.IpHasher;
import ma.affilatelink.affiliate.services.CommissionService;
import ma.affilatelink.affiliate.util.CommissionCalculator;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClickServiceImpl implements ClickService {

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final IpHasher ipHasher;
    private final OfferApi offerApi;
    private final CommissionService commissionService;
    private final CommissionCalculator commissionCalculator;
    private final AffiliateRulesProperties rules;
    private final ma.affilatelink.affiliate.metrics.AffiliateMetrics metrics;

    @Override
    @Transactional
    public ClickRedirect registerClick(String linkCode, String ipAddress) {
        Participation participation = participationRepository.findByLinkCode(linkCode)
                .filter(Participation::isActive)
                .orElseThrow(() -> new NoSuchElementException("Affiliate link not found"));

        String destinationUrl = offerApi.findDestinationUrl(participation.getCampaignId())
                .orElseThrow(() -> new NoSuchElementException("Affiliate link not found"));

        CampaignTerms terms = offerApi.findCampaignTerms(participation.getCampaignId())
                .orElseThrow(() -> new NoSuchElementException("Affiliate link not found"));

        String ipHash = ipHasher.hash(ipAddress);
        boolean billable = !clickRepository
                .existsByParticipation_IdAndIpHashAndBillableTrueAndCreatedAtAfter(
                        participation.getId(), ipHash, LocalDateTime.now().minus(rules.billableClickWindow()));

        Click click = clickRepository.save(
                new Click(UUID.randomUUID(), participation, ipHash, billable));

        metrics.clic(billable);
        log.info("Click registered (clickId={}, campaignId={}, billable={})",
                click.getId(), participation.getCampaignId(), billable);

        if (billable && "CPC".equals(terms.payoutModel())) {
            BigDecimal amount = commissionCalculator.amountFor(terms, null);
            if (amount.signum() > 0) {
                commissionService.createPending(participation.getCampaignId(), click, null, amount);
            }
        }

        return new ClickRedirect(click.getId(), destinationUrl);
    }
}
