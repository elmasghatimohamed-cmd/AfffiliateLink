package ma.affilatelink.affiliate.controllers;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.BudgetResponse;
import ma.affilatelink.affiliate.services.BudgetService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class BudgetController {

    private final BudgetService budgetService;

    @GetMapping("/api/campaigns/{id}/budget")
    public BudgetResponse getBudget(@PathVariable("id") Long campaignId) {
        Long advertiserId = Long.valueOf(
                SecurityContextHolder.getContext().getAuthentication().getName());

        return budgetService.getBudget(advertiserId, campaignId);
    }
}
