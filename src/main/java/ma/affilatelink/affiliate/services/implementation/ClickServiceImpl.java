package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.ClickRedirect;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Participation;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.ParticipationRepository;
import ma.affilatelink.affiliate.services.ClickService;
import ma.affilatelink.affiliate.util.IpHasher;
import ma.affilatelink.offer.api.OfferApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClickServiceImpl implements ClickService {

    private static final Duration BILLABLE_WINDOW = Duration.ofMinutes(10);

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final IpHasher ipHasher;
    private final OfferApi offerApi;

    @Override
    @Transactional
    public ClickRedirect registerClick(String linkCode, String ipAddress) {
        Participation participation = participationRepository.findByLinkCode(linkCode)
                .filter(Participation::isActive)
                .orElseThrow(() -> new NoSuchElementException("Affiliate link not found"));

        String destinationUrl = offerApi.findDestinationUrl(participation.getCampaignId())
                .orElseThrow(() -> new NoSuchElementException("Affiliate link not found"));

        String ipHash = ipHasher.hash(ipAddress);
        boolean billable = !clickRepository
                .existsByParticipationIdAndIpHashAndBillableTrueAndCreatedAtAfter(
                        participation.getId(), ipHash, LocalDateTime.now().minus(BILLABLE_WINDOW));

        Click click = clickRepository.save(
                new Click(UUID.randomUUID(), participation.getId(), ipHash, billable));

        return new ClickRedirect(click.getId(), destinationUrl);
    }
}
