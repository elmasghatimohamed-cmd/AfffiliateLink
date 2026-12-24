package ma.affilatelink.affiliate.controllers;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.CampaignPerformance;
import ma.affilatelink.affiliate.dto.response.PublisherParticipationStats;
import ma.affilatelink.affiliate.services.DashboardService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/api/publishers/me/dashboard")
    public Page<PublisherParticipationStats> publisherDashboard(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return dashboardService.getPublisherDashboard(currentProfileId(), pageable);
    }

    @GetMapping("/api/advertisers/me/dashboard")
    public Page<CampaignPerformance> advertiserDashboard(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return dashboardService.getAdvertiserDashboard(currentProfileId(), pageable);
    }

    @GetMapping("/api/campaigns/{id}/performance")
    public CampaignPerformance campaignPerformance(@PathVariable("id") Long campaignId) {
        return dashboardService.getCampaignPerformance(currentProfileId(), campaignId);
    }

    private Long currentProfileId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
