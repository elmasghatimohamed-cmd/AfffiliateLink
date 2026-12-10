package ma.affilatelink.affiliate.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record PublisherParticipationStats(
        Long participationId,
        boolean active,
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
        List<RejectedCommissionResponse> rejectedCommissions
) {
}
