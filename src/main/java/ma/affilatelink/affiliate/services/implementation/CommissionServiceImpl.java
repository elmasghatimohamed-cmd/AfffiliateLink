package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.request.CommissionDecisionRequest;
import ma.affilatelink.affiliate.dto.response.CommissionResponse;
import ma.affilatelink.affiliate.enums.CommissionDecision;
import ma.affilatelink.common.exceptions.InvalidCommissionStatusException;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Commission;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.repositories.CommissionRepository;
import ma.affilatelink.affiliate.services.BudgetService;
import ma.affilatelink.affiliate.services.CommissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class CommissionServiceImpl implements CommissionService {

    private final BudgetService budgetService;
    private final CommissionRepository commissionRepository;
    private final OfferApi offerApi;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean createPending(Long campaignId, Click click, Conversion conversion, BigDecimal amount) {
        if (!budgetService.tryReserve(campaignId, amount)) {
            return false;
        }
        commissionRepository.save(new Commission(campaignId, click, conversion, amount));
        return true;
    }

    @Override
    @Transactional
    public CommissionResponse decide(Long advertiserId, Long commissionId, CommissionDecisionRequest request) {
        Commission commission = commissionRepository.findByIdForUpdate(commissionId)
                .orElseThrow(() -> new NoSuchElementException("Commission not found"));

        CampaignTerms terms = offerApi.findCampaignTerms(commission.getCampaignId())
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        if (!terms.advertiserId().equals(advertiserId)) {
            throw new ResourceOwnershipException();
        }

        boolean reject = request.decision() == CommissionDecision.REFUSER;
        if (reject && (request.reason() == null || request.reason().isBlank())) {
            throw new IllegalArgumentException("reason is required to reject a commission");
        }
        if (!commission.isPending()) {
            throw new InvalidCommissionStatusException("Commission has already been decided");
        }

        if (reject) {
            commission.reject(request.reason().trim());
            budgetService.release(commission.getCampaignId(), commission.getAmount());
        } else {
            commission.validate();
        }
        return CommissionResponse.from(commission);
    }
}
