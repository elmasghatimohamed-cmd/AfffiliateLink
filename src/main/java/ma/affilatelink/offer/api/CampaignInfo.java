package ma.affilatelink.offer.api;

import java.math.BigDecimal;

public record CampaignInfo(
        Long id,
        boolean active,
        BigDecimal budget
) {
}
