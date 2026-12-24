package ma.affilatelink.offer.api;

import java.math.BigDecimal;

public record CampaignTerms(Long campaignId, Long advertiserId, String payoutModel, BigDecimal payoutValue) {
}
