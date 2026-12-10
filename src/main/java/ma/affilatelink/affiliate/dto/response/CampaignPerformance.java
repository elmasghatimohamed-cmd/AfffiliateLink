package ma.affilatelink.affiliate.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CampaignPerformance(
        Long campaignId,
        String campaignName,
        String offerTitle,
        String payoutModel,
        String campaignStatus,
        long billableClicks,
        long nonBillableClicks,
        long conversions,
        BigDecimal pendingAmount,
        BigDecimal validatedAmount,
        BigDecimal totalBudget,
        BigDecimal committedAmount,
        List<RejectedCommissionResponse> rejectedCommissions
) {
}
