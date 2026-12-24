package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.response.ParticipationResponse;

public interface ParticipationService {

    ParticipationResponse join(Long publisherId, Long campaignId);
}
