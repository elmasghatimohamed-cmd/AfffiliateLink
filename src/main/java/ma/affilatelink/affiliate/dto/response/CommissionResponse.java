package ma.affilatelink.affiliate.dto.response;

import ma.affilatelink.affiliate.entities.Commission;
import ma.affilatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;

public record CommissionResponse(
        Long id,
        Long campaignId,
        CommissionStatus status,
        BigDecimal amount,
        String rejectionReason
) {
    public static CommissionResponse from(Commission commission) {
        return new CommissionResponse(commission.getId(), commission.getCampaignId(),
                commission.getStatus(), commission.getAmount(), commission.getRejectionReason());
    }
}
