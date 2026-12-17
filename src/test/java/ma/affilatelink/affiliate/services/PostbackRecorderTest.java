package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.request.PostbackRequest;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.enums.ConversionType;
import ma.affilatelink.affiliate.repositories.ClickRepository;
import ma.affilatelink.affiliate.repositories.CommissionRepository;
import ma.affilatelink.affiliate.repositories.ConversionRepository;
import ma.affilatelink.affiliate.services.implementation.PostbackRecorder;
import ma.affilatelink.affiliate.util.CommissionCalculator;
import ma.affilatelink.common.exceptions.InvalidPostbackException;
import ma.affilatelink.offer.api.CampaignTerms;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostbackRecorderTest {

    private static final Long CAMPAIGN_ID = 10L;
    private static final Long ADVERTISER_ID = 55L;

    private final Click click = new Click(UUID.randomUUID(), null, "hash", true);
    private final PostbackRequest request =
            new PostbackRequest(click.getId(), "ORD-1", ConversionType.VENTE, null);
    private final CampaignTerms terms =
            new CampaignTerms(CAMPAIGN_ID, ADVERTISER_ID, "CPA_FIXED", BigDecimal.TEN);
    private final Conversion saved =
            new Conversion(click, ADVERTISER_ID, "ORD-1", ConversionType.VENTE, null);

    @Mock
    private ConversionRepository conversionRepository;

    @Mock
    private CommissionService commissionService;

    @Mock
    private CommissionCalculator commissionCalculator;

    @Mock
    private ClickRepository clickRepository;

    @Mock
    private CommissionRepository commissionRepository;

    @InjectMocks
    private PostbackRecorder recorder;

    @BeforeEach
    void setUp() {
        when(clickRepository.findByIdForUpdate(click.getId())).thenReturn(Optional.of(click));
        when(conversionRepository.saveAndFlush(any(Conversion.class))).thenReturn(saved);
    }

    @Test
    void createsCommissionForTheFirstPostbackOfAClick() {
        when(commissionRepository.existsByClick_Id(click.getId())).thenReturn(false);
        when(commissionCalculator.amountFor(terms, null)).thenReturn(BigDecimal.TEN);
        when(commissionService.createPending(CAMPAIGN_ID, click, saved, BigDecimal.TEN)).thenReturn(true);

        assertSame(saved, recorder.record(click, ADVERTISER_ID, request, terms));

        verify(clickRepository).findByIdForUpdate(click.getId());
        verify(commissionService).createPending(CAMPAIGN_ID, click, saved, BigDecimal.TEN);
    }

    @Test
    void refusesASecondCommissionOnTheSameClick() {
        when(commissionRepository.existsByClick_Id(click.getId())).thenReturn(true);

        assertThrows(InvalidPostbackException.class,
                () -> recorder.record(click, ADVERTISER_ID, request, terms));

        verifyNoInteractions(commissionService, commissionCalculator);
    }
}
