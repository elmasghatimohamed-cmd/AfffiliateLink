package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.CommissionRepository;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.services.CommissionService;
import ma.affilatelink.affiliate.util.CommissionCalculator;
import ma.affilatelink.common.exceptions.InvalidPostbackException;
import ma.affilatelink.common.exceptions.RaisonRefus;
import ma.affilatelink.offer.api.CampaignTerms;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

@Component
@RequiredArgsConstructor
public class PostbackRecorder {

    private final ConversionRepository conversionRepository;
    private final CommissionService commissionService;
    private final CommissionCalculator commissionCalculator;
    private final ClickRepository clickRepository;
    private final CommissionRepository commissionRepository;

    @Transactional
    public Conversion record(Click click, Long advertiserId, PostbackRequest request, CampaignTerms terms) {
        boolean cpc = "CPC".equals(terms.payoutModel());
        if (!cpc) {
            clickRepository.findByIdForUpdate(click.getId())
                    .orElseThrow(() -> new NoSuchElementException("Click not found"));
        }

        Conversion conversion = conversionRepository.saveAndFlush(new Conversion(
                click, advertiserId, request.orderId(), request.type(), request.orderAmount()));

        if (cpc) {
            return conversion;
        }
        if (commissionRepository.existsByClick_Id(click.getId())) {
            throw new InvalidPostbackException(RaisonRefus.CLIC_DEJA_COMMISSIONNE, "A commission already exists for this click");
        }

        BigDecimal amount = commissionCalculator.amountFor(terms, request.orderAmount());
        if (amount.signum() <= 0) {
            throw new InvalidPostbackException(RaisonRefus.MONTANT_INVALIDE, "Commission amount must be positive");
        }
        if (!commissionService.createPending(terms.campaignId(), click, conversion, amount)) {
            throw new InvalidPostbackException(RaisonRefus.BUDGET_EPUISE, "Insufficient campaign budget");
        }
        return conversion;
    }
}
