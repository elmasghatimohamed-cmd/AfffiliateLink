package ma.affilatelink.affiliate.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.request.CommissionDecisionRequest;
import ma.affilatelink.affiliate.dto.response.CommissionResponse;
import ma.affilatelink.affiliate.services.CommissionService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class CommissionController {

    private final CommissionService commissionService;

    @PatchMapping("/api/commissions/{id}")
    public CommissionResponse decide(@PathVariable("id") Long commissionId,
                                     @Valid @RequestBody CommissionDecisionRequest request) {
        Long advertiserId = Long.valueOf(
                SecurityContextHolder.getContext().getAuthentication().getName());

        return commissionService.decide(advertiserId, commissionId, request);
    }
}
