package ma.affilatelink.offer.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.common.metrics.AfterCommit;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CampaignMetrics {

    private final MeterRegistry registry;

    public void pause(String cause, int campagnes) {
        if (campagnes == 0) {
            return;
        }
        AfterCommit.run(() -> registry
                .counter("affiliate.campagnes.pauses", "cause", cause).increment(campagnes));
    }
}
