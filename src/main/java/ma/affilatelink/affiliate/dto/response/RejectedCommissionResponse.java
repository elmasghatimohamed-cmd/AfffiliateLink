package ma.affilatelink.affiliate.dto.response;

import java.math.BigDecimal;

public record RejectedCommissionResponse(
        Long commissionId,
        BigDecimal amount,
        String reason
) {
}
