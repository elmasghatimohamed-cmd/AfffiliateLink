package ma.affilatelink.affiliate.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.affilatelink.affiliate.entities.Conversion;
import ma.affilatelink.affiliate.enums.ConversionType;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AffiliateMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final AffiliateMetrics metrics = new AffiliateMetrics(registry);

    @Test
    void timesPostbacksWithResultAndReason() {
        metrics.postback(metrics.startPostback(), "refuse", "BUDGET_EPUISE");

        assertEquals(1, registry.get("affiliate.postbacks")
                .tags("resultat", "refuse", "raison", "BUDGET_EPUISE").timer().count());
    }

    @Test
    void countsRateLimitedPostbacks() {
        metrics.postbackLimite();

        assertEquals(1, registry.get("affiliate.postbacks.limites").counter().count());
    }

    @Test
    void countsClicksByBillability() {
        metrics.clic(true);
        metrics.clic(false);

        assertEquals(1, registry.get("affiliate.clics").tag("facturable", "true").counter().count());
        assertEquals(1, registry.get("affiliate.clics").tag("facturable", "false").counter().count());
    }

    @Test
    void countsCommissionsByModel() {
        metrics.commission(null);
        metrics.commission(conversion(ConversionType.INSCRIPTION));
        metrics.commission(conversion(ConversionType.VENTE));

        assertEquals(1, registry.get("affiliate.commissions").tag("modele", "CPC").counter().count());
        assertEquals(1, registry.get("affiliate.commissions").tag("modele", "CPL").counter().count());
        assertEquals(1, registry.get("affiliate.commissions").tag("modele", "CPA").counter().count());
    }

    @Test
    void countsDecisions() {
        metrics.decision(false);
        metrics.decision(true);

        assertEquals(1, registry.get("affiliate.commissions.decisions")
                .tag("decision", "validee").counter().count());
        assertEquals(1, registry.get("affiliate.commissions.decisions")
                .tag("decision", "refusee").counter().count());
    }

    @Test
    void countsOnlyAfterTheTransactionCommits() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            metrics.clic(true);
            assertNull(registry.find("affiliate.clics").counter());

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            assertEquals(1, registry.get("affiliate.clics").counter().count());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private Conversion conversion(ConversionType type) {
        return new Conversion(null, 1L, "ORD-1", type, null);
    }
}
