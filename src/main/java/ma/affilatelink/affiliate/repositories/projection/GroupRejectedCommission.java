package ma.affilatelink.affiliate.repositories.projection;

import java.math.BigDecimal;

public interface GroupRejectedCommission {

    Long getGroupId();

    Long getCommissionId();

    BigDecimal getAmount();

    String getReason();
}
