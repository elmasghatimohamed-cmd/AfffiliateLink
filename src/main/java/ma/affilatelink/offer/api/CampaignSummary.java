package ma.affilatelink.offer.api;

public record CampaignSummary(
        Long id,
        String name,
        String offerTitle,
        String payoutModel,
        String status
) {
}
