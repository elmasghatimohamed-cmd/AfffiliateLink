package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.response.CampaignPerformance;
import ma.affilatelink.affiliate.dto.response.PublisherParticipationStats;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DashboardService {

    Page<PublisherParticipationStats> getPublisherDashboard(Long publisherId, Pageable pageable);

    Page<CampaignPerformance> getAdvertiserDashboard(Long advertiserId, Pageable pageable);

    CampaignPerformance getCampaignPerformance(Long advertiserId, Long campaignId);
}
