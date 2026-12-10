package ma.affilatelink.affiliate.dto.response;

import java.math.BigDecimal;

public record BudgetResponse(
        Long campaignId,
        BigDecimal totalAmount,
        BigDecimal committedAmount,
        BigDecimal remainingAmount
) {
}
