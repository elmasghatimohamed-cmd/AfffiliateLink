
package ma.affilatelink.offer.listeners;

import ma.affilatelink.offer.entities.Campaign;
import ma.affilatelink.offer.enums.CampaignStatus;
import ma.affilatelink.offer.repositories.CampaignRepository;
import ma.affilatelink.profil.events.ProfileSuspended;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

class ProfileSuspendedListenerTest {

    private CampaignRepository campaignRepository;
    private ProfileSuspendedListener listener;
    private ma.affilatelink.offer.metrics.CampaignMetrics metrics;

    @BeforeEach
    void setUp() {
        campaignRepository = mock(CampaignRepository.class);

        metrics = mock(ma.affilatelink.offer.metrics.CampaignMetrics.class);

        listener = new ProfileSuspendedListener(
                campaignRepository,
                metrics
        );
    }

    @Test
    void shouldPauseActiveCampaigns() {
        Long advertiserId = 1L;

        Campaign firstCampaign = mock(Campaign.class);
        Campaign secondCampaign = mock(Campaign.class);

        when(campaignRepository.findByOffer_AdvertiserIdAndStatus(
                advertiserId,
                CampaignStatus.ACTIVE
        )).thenReturn(List.of(firstCampaign, secondCampaign));

        ProfileSuspended event = new ProfileSuspended(advertiserId);

        listener.on(event);

        verify(campaignRepository).findByOffer_AdvertiserIdAndStatus(
                advertiserId,
                CampaignStatus.ACTIVE
        );

        verify(firstCampaign).setStatus(CampaignStatus.PAUSED);
        verify(secondCampaign).setStatus(CampaignStatus.PAUSED);
        verify(metrics).pause("advertiser_suspendu", 2);
    }

    @Test
    void shouldDoNothingWhenNoActiveCampaignsExist() {
        Long advertiserId = 1L;

        when(campaignRepository.findByOffer_AdvertiserIdAndStatus(
                advertiserId,
                CampaignStatus.ACTIVE
        )).thenReturn(List.of());

        ProfileSuspended event = new ProfileSuspended(advertiserId);

        listener.on(event);

        verify(campaignRepository).findByOffer_AdvertiserIdAndStatus(
                advertiserId,
                CampaignStatus.ACTIVE
        );

        verifyNoMoreInteractions(campaignRepository, metrics);
    }
}
