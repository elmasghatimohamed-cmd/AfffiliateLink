package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;

import java.math.BigDecimal;

public interface CommissionService {

    boolean createPending(Long campaignId, Click click, Conversion conversion, BigDecimal amount);
}
