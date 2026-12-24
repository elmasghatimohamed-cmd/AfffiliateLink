package ma.affilatelink.affiliate.services.implementation;

import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.dto.response.CampaignPerformance;
import ma.affilatelink.affiliate.dto.response.PublisherParticipationStats;
import ma.affilatelink.affiliate.dto.response.RejectedCommissionResponse;
import ma.affilatelink.affiliate.entities.CampaignBudget;
import ma.affilatelink.affiliate.entities.Participation;
import ma.affilatelink.affiliate.enums.CommissionStatus;
import ma.affilatelink.affiliate.repositories.CampaignBudgetRepository;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.CommissionRepository;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.repositories.ParticipationRepository;
import ma.affilatelink.affiliate.repositories.projection.GroupAmountByStatus;
import ma.affilatelink.affiliate.repositories.projection.GroupBillableCount;
import ma.affilatelink.affiliate.repositories.projection.GroupCount;
import ma.affilatelink.affiliate.repositories.projection.GroupRejectedCommission;
import ma.affilatelink.affiliate.services.DashboardService;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.CampaignSummary;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final ConversionRepository conversionRepository;
    private final CommissionRepository commissionRepository;
    private final CampaignBudgetRepository campaignBudgetRepository;
    private final OfferApi offerApi;

    @Override
    @Transactional(readOnly = true)
    public Page<PublisherParticipationStats> getPublisherDashboard(Long publisherId, Pageable pageable) {
        Page<Participation> page = participationRepository.findByPublisherId(publisherId, pageable);
        if (page.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, page.getTotalElements());
        }

        List<Long> participationIds = page.getContent().stream().map(Participation::getId).toList();
        List<Long> campaignIds = page.getContent().stream().map(Participation::getCampaignId).distinct().toList();

        Map<Long, Metrics> metrics = loadMetrics(participationIds,
                clickRepository::countByParticipationIds,
                conversionRepository::countByParticipationIds,
                commissionRepository::sumByParticipationIds,
                commissionRepository::findRejectedByParticipationIds);
        Map<Long, CampaignSummary> campaigns = offerApi.findCampaignSummaries(campaignIds).stream()
                .collect(Collectors.toMap(CampaignSummary::id, Function.identity()));

        return page.map(p -> {
            Metrics m = metrics.get(p.getId());
            CampaignSummary c = campaigns.get(p.getCampaignId());
            return new PublisherParticipationStats(p.getId(), p.isActive(), p.getCampaignId(),
                    c == null ? null : c.name(), c == null ? null : c.offerTitle(),
                    c == null ? null : c.payoutModel(), c == null ? null : c.status(),
                    m.billable, m.nonBillable, m.conversions, m.pending, m.validated, m.rejected);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CampaignPerformance> getAdvertiserDashboard(Long advertiserId, Pageable pageable) {
        Page<CampaignSummary> page = offerApi.findCampaignsByAdvertiser(advertiserId, pageable);
        return new PageImpl<>(toPerformances(page.getContent()), pageable, page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public CampaignPerformance getCampaignPerformance(Long advertiserId, Long campaignId) {
        CampaignTerms terms = offerApi.findCampaignTerms(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        if (!terms.advertiserId().equals(advertiserId)) {
            throw new ResourceOwnershipException();
        }

        CampaignSummary summary = offerApi.findCampaignSummaries(List.of(campaignId)).stream()
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Campaign not found"));
        return toPerformances(List.of(summary)).get(0);
    }

    private List<CampaignPerformance> toPerformances(List<CampaignSummary> campaigns) {
        if (campaigns.isEmpty()) {
            return List.of();
        }

        List<Long> campaignIds = campaigns.stream().map(CampaignSummary::id).toList();
        Map<Long, Metrics> metrics = loadMetrics(campaignIds,
                clickRepository::countByCampaignIds,
                conversionRepository::countByCampaignIds,
                commissionRepository::sumByCampaignIds,
                commissionRepository::findRejectedByCampaignIds);
        Map<Long, CampaignBudget> budgets = campaignBudgetRepository.findAllById(campaignIds).stream()
                .collect(Collectors.toMap(CampaignBudget::getCampaignId, Function.identity()));

        return campaigns.stream().map(c -> {
            Metrics m = metrics.get(c.id());
            CampaignBudget budget = budgets.get(c.id());
            return new CampaignPerformance(c.id(), c.name(), c.offerTitle(), c.payoutModel(), c.status(),
                    m.billable, m.nonBillable, m.conversions, m.pending, m.validated,
                    budget == null ? BigDecimal.ZERO : budget.getTotalAmount(),
                    budget == null ? BigDecimal.ZERO : budget.getCommittedAmount(),
                    m.rejected);
        }).toList();
    }

    private Map<Long, Metrics> loadMetrics(
            List<Long> ids,
            Function<List<Long>, List<GroupBillableCount>> clicks,
            Function<List<Long>, List<GroupCount>> conversions,
            Function<List<Long>, List<GroupAmountByStatus>> amounts,
            Function<List<Long>, List<GroupRejectedCommission>> rejected) {

        Map<Long, Metrics> metrics = new HashMap<>();
        ids.forEach(id -> metrics.put(id, new Metrics()));

        clicks.apply(ids).forEach(r -> metrics.get(r.getGroupId()).addClicks(r.getBillable(), r.getTotal()));
        conversions.apply(ids).forEach(r -> metrics.get(r.getGroupId()).conversions = r.getTotal());
        amounts.apply(ids).forEach(r -> metrics.get(r.getGroupId()).addAmount(r.getStatus(), r.getTotal()));
        rejected.apply(ids).forEach(r -> metrics.get(r.getGroupId()).rejected.add(
                new RejectedCommissionResponse(r.getCommissionId(), r.getAmount(), r.getReason())));
        return metrics;
    }

    private static final class Metrics {
        private long billable;
        private long nonBillable;
        private long conversions;
        private BigDecimal pending = BigDecimal.ZERO;
        private BigDecimal validated = BigDecimal.ZERO;
        private final List<RejectedCommissionResponse> rejected = new ArrayList<>();

        private void addClicks(boolean isBillable, long total) {
            if (isBillable) {
                billable = total;
            } else {
                nonBillable = total;
            }
        }

        private void addAmount(CommissionStatus status, BigDecimal total) {
            if (status == CommissionStatus.EN_ATTENTE) {
                pending = total;
            } else if (status == CommissionStatus.VALIDEE) {
                validated = total;
            }
        }
    }
}
