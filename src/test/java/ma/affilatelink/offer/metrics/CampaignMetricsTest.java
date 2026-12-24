package ma.affilatelink.offer.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CampaignMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final CampaignMetrics metrics = new CampaignMetrics(registry);

    @Test
    void countsPausedCampaignsByCause() {
        metrics.pause("advertiser_suspendu", 3);

        assertEquals(3, registry.get("affiliate.campagnes.pauses")
                .tag("cause", "advertiser_suspendu").counter().count());
    }

    @Test
    void recordsNothingWhenNoCampaignWasPaused() {
        metrics.pause("budget_epuise", 0);

        assertNull(registry.find("affiliate.campagnes.pauses").counter());
    }
}
