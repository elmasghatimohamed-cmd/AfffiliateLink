package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.response.BudgetResponse;

import java.math.BigDecimal;

public interface BudgetService {

    boolean tryReserve(Long campaignId, BigDecimal amount);

    BudgetResponse getBudget(Long advertiserId, Long campaignId);
}
