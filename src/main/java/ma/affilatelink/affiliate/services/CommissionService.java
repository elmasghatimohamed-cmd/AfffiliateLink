package ma.affilatelink.affiliate.services;

import ma.affilatelink.affiliate.dto.request.CommissionDecisionRequest;
import ma.affilatelink.affiliate.dto.response.CommissionResponse;
import ma.affilatelink.affiliate.entities.Click;
import ma.affilatelink.affiliate.entities.Conversion;

import java.math.BigDecimal;

public interface CommissionService {

    boolean createPending(Long campaignId, Click click, Conversion conversion, BigDecimal amount);

    CommissionResponse decide(Long advertiserId, Long commissionId, CommissionDecisionRequest request);
}
