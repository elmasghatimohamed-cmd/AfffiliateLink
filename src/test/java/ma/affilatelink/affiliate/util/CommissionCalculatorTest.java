package ma.affilatelink.affiliate.util;

import ma.affilatelink.offer.api.CampaignTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommissionCalculatorTest {

    private final CommissionCalculator calculator = new CommissionCalculator();

    @Test
    void usesPayoutValueForFixedModels() {
        CampaignTerms terms = new CampaignTerms(10L, 55L, "CPA_FIXED", new BigDecimal("25"));

        assertEquals(new BigDecimal("25.00"), calculator.amountFor(terms, null));
    }

    @Test
    void appliesPercentageAndRoundsHalfUp() {
        CampaignTerms terms = new CampaignTerms(10L, 55L, "CPA_PERCENT", new BigDecimal("12.5"));

        assertEquals(new BigDecimal("12.51"), calculator.amountFor(terms, new BigDecimal("100.04")));
    }
}
