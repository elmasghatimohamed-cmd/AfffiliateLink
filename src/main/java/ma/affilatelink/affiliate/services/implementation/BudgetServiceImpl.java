package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.BudgetResponse;
import ma.affilatelink.affiliate.entities.CampaignBudget;
import ma.affilatelink.affiliate.repositories.CampaignBudgetRepository;
import ma.affilatelink.affiliate.services.BudgetService;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.BudgetInsuffisant;
import ma.affilatelink.offer.api.BudgetMisAJour;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private final CampaignBudgetRepository campaignBudgetRepository;
    private final OfferApi offerApi;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean tryReserve(Long campaignId, BigDecimal amount) {
        CampaignBudget budget = campaignBudgetRepository.findByIdForUpdate(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Budget not found"));

        if (!budget.tryCommit(amount)) {
            eventPublisher.publishEvent(new BudgetInsuffisant(campaignId));
            return false;
        }

        eventPublisher.publishEvent(new BudgetMisAJour(campaignId, budget.remaining()));
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(Long campaignId, BigDecimal amount) {
        CampaignBudget budget = campaignBudgetRepository.findByIdForUpdate(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Budget not found"));

        budget.release(amount);
        eventPublisher.publishEvent(new BudgetMisAJour(campaignId, budget.remaining()));
    }

    @Override
    @Transactional(readOnly = true)
    public BudgetResponse getBudget(Long advertiserId, Long campaignId) {
        CampaignTerms terms = offerApi.findCampaignTerms(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        if (!terms.advertiserId().equals(advertiserId)) {
            throw new ResourceOwnershipException();
        }

        return campaignBudgetRepository.findById(campaignId)
                .map(budget -> new BudgetResponse(campaignId, budget.getTotalAmount(),
                        budget.getCommittedAmount(), budget.remaining()))
                .orElseGet(() -> untouchedBudget(campaignId));
    }

    private BudgetResponse untouchedBudget(Long campaignId) {
        BigDecimal total = offerApi.findCampaign(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"))
                .budget();

        return new BudgetResponse(campaignId, total, BigDecimal.ZERO, total);
    }
}
