package ma.affilatelink.affiliate.services.implementation;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.config.AffiliateRulesProperties;
import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.dto.response.ConversionResponse;
import ma.affilatelink.affiliate.dto.response.PostbackResult;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.enums.ConversionType;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.services.PostbackService;
import ma.affilatelink.common.exceptions.InvalidPostbackException;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostbackServiceImpl implements PostbackService {

    private final ConversionRepository conversionRepository;
    private final ClickRepository clickRepository;
    private final OfferApi offerApi;
    private final PostbackRecorder postbackRecorder;
    private final AffiliateRulesProperties rules;

    @Override
    public PostbackResult register(Long advertiserId, PostbackRequest request) {
        try {
            PostbackResult result = process(advertiserId, request);
            log.info("Postback processed (advertiserId={}, clickId={}, result={})",
                    advertiserId, request.clickId(), result.created() ? "accepted" : "duplicate");
            return result;
        } catch (InvalidPostbackException | ResourceOwnershipException
                 | NoSuchElementException | IllegalArgumentException e) {
            log.warn("Postback refused (advertiserId={}, clickId={}, reason={})",
                    advertiserId, request.clickId(), e.getMessage());
            throw e;
        }
    }

    private PostbackResult process(Long advertiserId, PostbackRequest request) {
        Optional<Conversion> existing = conversionRepository
                .findByAdvertiserIdAndOrderId(advertiserId, request.orderId());
        if (existing.isPresent()) {
            return new PostbackResult(toResponse(existing.get()), false);
        }

        Click click = clickRepository.findWithParticipationById(request.clickId())
                .orElseThrow(() -> new NoSuchElementException("Click not found"));
        CampaignTerms terms = offerApi.findCampaignTerms(click.getParticipation().getCampaignId())
                .orElseThrow(() -> new NoSuchElementException("Click not found"));

        if (!terms.advertiserId().equals(advertiserId)) {
            throw new ResourceOwnershipException();
        }
        if (!click.getParticipation().isActive()) {
            throw new InvalidPostbackException("Campaign is not active");
        }
        if (click.getCreatedAt().isBefore(LocalDateTime.now().minus(rules.attributionWindow()))) {
            throw new InvalidPostbackException("Attribution window exceeded");
        }
        if (!click.isBillable()) {
            throw new InvalidPostbackException("Click is not billable");
        }
        if (!isCompatible(request.type(), terms.payoutModel())) {
            throw new InvalidPostbackException(
                    "Conversion type does not match the campaign payout model");
        }
        if ("CPA_PERCENT".equals(terms.payoutModel()) && request.orderAmount() == null) {
            throw new IllegalArgumentException("orderAmount is required for CPA_PERCENT campaigns");
        }

        try {
            Conversion saved = postbackRecorder.record(click, advertiserId, request, terms);
            return new PostbackResult(toResponse(saved), true);
        } catch (DataIntegrityViolationException e) {
            return conversionRepository
                    .findByAdvertiserIdAndOrderId(advertiserId, request.orderId())
                    .map(conversion -> new PostbackResult(toResponse(conversion), false))
                    .orElseThrow(() -> e);
        }
    }

    private boolean isCompatible(ConversionType type, String payoutModel) {
        return switch (payoutModel) {
            case "CPC" -> true;
            case "CPL" -> type == ConversionType.INSCRIPTION;
            case "CPA_FIXED", "CPA_PERCENT" -> type == ConversionType.VENTE;
            default -> false;
        };
    }

    private ConversionResponse toResponse(Conversion conversion) {
        return new ConversionResponse(
                conversion.getId(),
                conversion.getClick().getId(),
                conversion.getOrderId(),
                conversion.getType(),
                conversion.getOrderAmount(),
                conversion.getCreatedAt());
    }
}
