package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.services.CommissionService;
import ma.affilatelink.affiliate.util.CommissionCalculator;
import ma.affilatelink.common.exceptions.InvalidPostbackException;
import ma.affilatelink.offer.api.CampaignTerms;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class PostbackRecorder {

    private final ConversionRepository conversionRepository;
    private final CommissionService commissionService;
    private final CommissionCalculator commissionCalculator;

    @Transactional
    public Conversion record(Click click, Long advertiserId, PostbackRequest request, CampaignTerms terms) {
        Conversion conversion = conversionRepository.saveAndFlush(new Conversion(
                click, advertiserId, request.orderId(), request.type(), request.orderAmount()));

        if ("CPC".equals(terms.payoutModel())) {
            return conversion;
        }

        BigDecimal amount = commissionCalculator.amountFor(terms, request.orderAmount());
        if (amount.signum() <= 0) {
            throw new InvalidPostbackException("Commission amount must be positive");
        }
        if (!commissionService.createPending(terms.campaignId(), click, conversion, amount)) {
            throw new InvalidPostbackException("Insufficient campaign budget");
        }
        return conversion;
    }
}
