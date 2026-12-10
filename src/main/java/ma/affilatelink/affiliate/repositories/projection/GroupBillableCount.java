package ma.affilatelink.affiliate.repositories.projection;

public interface GroupBillableCount {

    Long getGroupId();

    Boolean getBillable();

    Long getTotal();
}
