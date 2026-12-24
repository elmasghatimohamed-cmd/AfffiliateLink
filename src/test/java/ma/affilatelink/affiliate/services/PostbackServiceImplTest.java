package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.config.AffiliateRulesProperties;
import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.dto.response.PostbackResult;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.entities.Participation;
import ma.affilatelink.affiliate.enums.ConversionType;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.services.implementation.PostbackRecorder;
import ma.affilatelink.affiliate.services.implementation.PostbackServiceImpl;
import ma.affilatelink.common.exceptions.InvalidPostbackException;
import ma.affilatelink.common.exceptions.ResourceOwnershipException;
import ma.affilatelink.offer.api.CampaignTerms;
import ma.affilatelink.offer.api.OfferApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostbackServiceImplTest {

    private static final Long CAMPAIGN_ID = 10L;
    private static final Long ADVERTISER_ID = 55L;
    private static final UUID CLICK_ID = UUID.randomUUID();

    private final PostbackRequest request =
            new PostbackRequest(CLICK_ID, "ORD-1", ConversionType.VENTE, null);

    @Mock
    private ConversionRepository conversionRepository;

    @Mock
    private ClickRepository clickRepository;

    @Mock
    private OfferApi offerApi;

    @Mock
    private PostbackRecorder postbackRecorder;

    @Mock
    private ma.affilatelink.affiliate.metrics.AffiliateMetrics metrics;

    private PostbackServiceImpl postbackService;

    @BeforeEach
    void setUp() {
        postbackService = new PostbackServiceImpl(
                conversionRepository, clickRepository, offerApi, postbackRecorder,
                new AffiliateRulesProperties(Duration.ofMinutes(10), Duration.ofDays(30)), metrics,
                io.micrometer.observation.ObservationRegistry.create());
    }

    @Test
    void recordsValidPostback() {
        Click click = givenClick(true);
        CampaignTerms terms = givenTermsOwnedBy(ADVERTISER_ID);
        Conversion saved = new Conversion(click, ADVERTISER_ID, "ORD-1", ConversionType.VENTE, null);
        when(postbackRecorder.record(click, ADVERTISER_ID, request, terms)).thenReturn(saved);

        PostbackResult result = postbackService.register(ADVERTISER_ID, request);

        assertTrue(result.created());
        org.mockito.Mockito.verify(metrics).postback(null, "accepte", "AUCUNE");
    }

    @Test
    void returnsExistingConversionWhenOrderIdAlreadyReceived() {
        Conversion existing = new Conversion(
                new Click(CLICK_ID, null, "hash", true), ADVERTISER_ID, "ORD-1", ConversionType.VENTE, null);
        when(conversionRepository.findByAdvertiserIdAndOrderId(ADVERTISER_ID, "ORD-1"))
                .thenReturn(Optional.of(existing));

        PostbackResult result = postbackService.register(ADVERTISER_ID, request);

        assertFalse(result.created());
        org.mockito.Mockito.verify(metrics).postback(null, "doublon", "AUCUNE");
        verifyNoInteractions(clickRepository, offerApi, postbackRecorder);
    }

    @Test
    void refusesNonBillableClick() {
        givenClick(false);
        givenTermsOwnedBy(ADVERTISER_ID);

        assertThrows(InvalidPostbackException.class,
                () -> postbackService.register(ADVERTISER_ID, request));
        verifyNoInteractions(postbackRecorder);
        org.mockito.Mockito.verify(metrics).postback(null, "refuse", "CLIC_NON_FACTURABLE");
    }

    @Test
    void refusesAdvertiserWhoDoesNotOwnTheCampaign() {
        givenClick(true);
        givenTermsOwnedBy(99L);

        assertThrows(ResourceOwnershipException.class,
                () -> postbackService.register(ADVERTISER_ID, request));
        verifyNoInteractions(postbackRecorder);
        org.mockito.Mockito.verify(metrics).postback(null, "refuse", "AUTRE_MARQUE");
    }

    private Click givenClick(boolean billable) {
        Participation participation = mock(Participation.class);
        when(participation.getCampaignId()).thenReturn(CAMPAIGN_ID);
        org.mockito.Mockito.lenient().when(participation.isActive()).thenReturn(true);
        Click click = new Click(CLICK_ID, participation, "hash", billable);
        when(conversionRepository.findByAdvertiserIdAndOrderId(ADVERTISER_ID, "ORD-1"))
                .thenReturn(Optional.empty());
        when(clickRepository.findWithParticipationById(CLICK_ID)).thenReturn(Optional.of(click));
        return click;
    }

    private CampaignTerms givenTermsOwnedBy(Long ownerId) {
        CampaignTerms terms = new CampaignTerms(CAMPAIGN_ID, ownerId, "CPA_FIXED", BigDecimal.TEN);
        when(offerApi.findCampaignTerms(CAMPAIGN_ID)).thenReturn(Optional.of(terms));
        return terms;
    }
}
