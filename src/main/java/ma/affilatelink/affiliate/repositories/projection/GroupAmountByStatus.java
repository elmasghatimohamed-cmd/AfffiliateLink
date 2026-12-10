package ma.affilatelink.affiliate.repositories.projection;

import ma.affilatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;

public interface GroupAmountByStatus {

    Long getGroupId();

    CommissionStatus getStatus();

    BigDecimal getTotal();
}
