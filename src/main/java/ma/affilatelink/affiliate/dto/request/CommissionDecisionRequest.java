package ma.affilatelink.affiliate.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.affilatelink.affiliate.enums.CommissionDecision;

public record CommissionDecisionRequest(
        @NotNull CommissionDecision decision,
        @Size(max = 255) String reason
) {
}
