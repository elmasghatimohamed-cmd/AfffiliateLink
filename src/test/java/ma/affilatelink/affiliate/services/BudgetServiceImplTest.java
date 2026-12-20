package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.response.BudgetResponse;
import ma.affilatelink.affiliate.entities.CampaignBudget;
import ma.affilatelink.affiliate.repositories.CampaignBudgetRepository;
import ma.affilatelink.affiliate.services.implementation.BudgetServiceImpl;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.BudgetInsuffisant;
import ma.affilatelink.offer.api.CampaignInfo;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    private static final Long CAMPAIGN_ID = 10L;
    private static final Long ADVERTISER_ID = 55L;

    @Mock
    private CampaignBudgetRepository campaignBudgetRepository;

    @Mock
    private OfferApi offerApi;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private BudgetServiceImpl budgetService;

    @Test
    void returnsStoredBudget() {
        givenCampaignOwnedBy(ADVERTISER_ID);
        CampaignBudget budget = mock(CampaignBudget.class);
        when(budget.getTotalAmount()).thenReturn(new BigDecimal("1000.00"));
        when(budget.getCommittedAmount()).thenReturn(new BigDecimal("250.00"));
        when(budget.remaining()).thenReturn(new BigDecimal("750.00"));
        when(campaignBudgetRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(budget));

        BudgetResponse response = budgetService.getBudget(ADVERTISER_ID, CAMPAIGN_ID);

        assertEquals(new BigDecimal("1000.00"), response.totalAmount());
        assertEquals(new BigDecimal("250.00"), response.committedAmount());
        assertEquals(new BigDecimal("750.00"), response.remainingAmount());
    }

    @Test
    void returnsCampaignBudgetWhenNoReservationYet() {
        givenCampaignOwnedBy(ADVERTISER_ID);
        when(campaignBudgetRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.empty());
        when(offerApi.findCampaign(CAMPAIGN_ID)).thenReturn(
                Optional.of(new CampaignInfo(CAMPAIGN_ID, true, new BigDecimal("1000.00"))));

        BudgetResponse response = budgetService.getBudget(ADVERTISER_ID, CAMPAIGN_ID);

        assertEquals(new BigDecimal("1000.00"), response.totalAmount());
        assertEquals(BigDecimal.ZERO, response.committedAmount());
        assertEquals(new BigDecimal("1000.00"), response.remainingAmount());
    }

    @Test
    void failsWhenCampaignDoesNotExist() {
        when(offerApi.findCampaignTerms(CAMPAIGN_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> budgetService.getBudget(ADVERTISER_ID, CAMPAIGN_ID));
        verifyNoInteractions(campaignBudgetRepository);
    }

    @Test
    void refusesAdvertiserWhoDoesNotOwnTheCampaign() {
        givenCampaignOwnedBy(99L);

        assertThrows(ResourceOwnershipException.class,
                () -> budgetService.getBudget(ADVERTISER_ID, CAMPAIGN_ID));
        verifyNoInteractions(campaignBudgetRepository);
    }

    @Test
    void publishesBudgetInsuffisantWhenReservationFails() {
        CampaignBudget budget = mock(CampaignBudget.class);
        when(budget.tryCommit(new BigDecimal("500.00"))).thenReturn(false);
        when(campaignBudgetRepository.findByIdForUpdate(CAMPAIGN_ID)).thenReturn(Optional.of(budget));

        assertFalse(budgetService.tryReserve(CAMPAIGN_ID, new BigDecimal("500.00")));

        verify(eventPublisher).publishEvent(new BudgetInsuffisant(CAMPAIGN_ID));
    }

    private void givenCampaignOwnedBy(Long ownerId) {
        when(offerApi.findCampaignTerms(CAMPAIGN_ID)).thenReturn(Optional.of(
                new CampaignTerms(CAMPAIGN_ID, ownerId, "CPA_FIXED", BigDecimal.TEN)));
    }
}
