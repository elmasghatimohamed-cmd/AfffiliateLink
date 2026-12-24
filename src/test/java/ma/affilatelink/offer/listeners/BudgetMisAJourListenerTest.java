package ma.affilatelink.offer.listeners;

import ma.affilatelink.offer.api.BudgetInsuffisant;
import ma.affilatelink.offer.api.BudgetMisAJour;
import ma.affilatelink.offer.entities.Campaign;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.enums.PayoutModel;
import ma.affilatelink.offer.repositories.CampaignRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetMisAJourListenerTest {

    private static final Long CAMPAIGN_ID = 10L;

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private ma.affilatelink.offer.metrics.CampaignMetrics metrics;

    private BudgetMisAJourListener listener;

    @BeforeEach
    void setUp() {
        listener = new BudgetMisAJourListener(campaignRepository, metrics,
                io.micrometer.observation.ObservationRegistry.create());
    }

    @Test
    void pausesFixedCampaignWhenRemainingIsBelowTheCommission() {
        Campaign campaign = givenCampaign(PayoutModel.CPA_FIXED, "400");

        listener.on(new BudgetMisAJour(CAMPAIGN_ID, new BigDecimal("200")));

        assertEquals(CampaignStatus.PAUSED, campaign.getStatus());
        verify(campaignRepository).save(campaign);
    }

    @Test
    void keepsFixedCampaignActiveWhenRemainingCoversTheCommission() {
        Campaign campaign = givenCampaign(PayoutModel.CPA_FIXED, "400");

        listener.on(new BudgetMisAJour(CAMPAIGN_ID, new BigDecimal("400")));

        assertEquals(CampaignStatus.ACTIVE, campaign.getStatus());
    }

    @Test
    void keepsPercentCampaignActiveWhileSomeBudgetRemains() {
        Campaign campaign = givenCampaign(PayoutModel.CPA_PERCENT, "10");

        listener.on(new BudgetMisAJour(CAMPAIGN_ID, new BigDecimal("5")));

        assertEquals(CampaignStatus.ACTIVE, campaign.getStatus());
    }

    @Test
    void pausesCampaignWhenNothingRemains() {
        Campaign campaign = givenCampaign(PayoutModel.CPA_PERCENT, "10");

        listener.on(new BudgetMisAJour(CAMPAIGN_ID, BigDecimal.ZERO));

        assertEquals(CampaignStatus.PAUSED, campaign.getStatus());
    }

    @Test
    void pausesCampaignWhenAKnownCommissionCannotBePaid() {
        Campaign campaign = givenCampaign(PayoutModel.CPA_PERCENT, "10");

        listener.on(new BudgetInsuffisant(CAMPAIGN_ID));

        assertEquals(CampaignStatus.PAUSED, campaign.getStatus());
        verify(campaignRepository).save(campaign);
    }

    private Campaign givenCampaign(PayoutModel model, String payoutValue) {
        Campaign campaign = new Campaign("test", LocalDate.now(), LocalDate.now().plusDays(30),
                new BigDecimal("1000"), model, new BigDecimal(payoutValue), CampaignStatus.ACTIVE, null);
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
        return campaign;
    }
}
