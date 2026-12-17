package ma.affilatelink.affiliate.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.enums.ConversionType;
import ma.affilatelink.common.metrics.AfterCommit;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AffiliateMetrics {

    private final MeterRegistry registry;

    public Timer.Sample startPostback() {
        return Timer.start(registry);
    }

    public void postback(Timer.Sample sample, String resultat, String raison) {
        sample.stop(registry.timer("affiliate.postbacks", "resultat", resultat, "raison", raison));
    }

    public void postbackLimite() {
        registry.counter("affiliate.postbacks.limites").increment();
    }

    public void clic(boolean facturable) {
        AfterCommit.run(() -> registry
                .counter("affiliate.clics", "facturable", String.valueOf(facturable)).increment());
    }

    public void commission(Conversion conversion) {
        String modele = modeleDe(conversion);
        AfterCommit.run(() -> registry.counter("affiliate.commissions", "modele", modele).increment());
    }

    public void decision(boolean refusee) {
        AfterCommit.run(() -> registry
                .counter("affiliate.commissions.decisions", "decision", refusee ? "refusee" : "validee")
                .increment());
    }

    private String modeleDe(Conversion conversion) {
        if (conversion == null) {
            return "CPC";
        }
        return conversion.getType() == ConversionType.INSCRIPTION ? "CPL" : "CPA";
    }
}
