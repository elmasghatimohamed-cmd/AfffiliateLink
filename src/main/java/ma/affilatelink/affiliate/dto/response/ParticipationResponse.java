package ma.affilatelink.affiliate.dto.response;

public record ParticipationResponse(
        Long id,
        Long campaignId,
        String linkCode,
        String affiliateLink
) {
}
