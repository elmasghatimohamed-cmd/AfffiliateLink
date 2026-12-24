package ma.affilatelink.affiliate.util;

import ma.affilatelink.offer.api.CampaignTerms;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CommissionCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public BigDecimal amountFor(CampaignTerms terms, BigDecimal orderAmount) {
        BigDecimal amount = "CPA_PERCENT".equals(terms.payoutModel())
                ? orderAmount.multiply(terms.payoutValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : terms.payoutValue();
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
