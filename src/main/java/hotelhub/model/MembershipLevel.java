package hotelhub.model;

import java.math.BigDecimal;

public enum MembershipLevel {
    REGULAR("1.00", false),
    SILVER("0.95", false),
    GOLD("0.90", true);

    private final BigDecimal priceFactor;
    private final boolean fullRefund;

    MembershipLevel(String priceFactor, boolean fullRefund) {
        this.priceFactor = new BigDecimal(priceFactor);
        this.fullRefund = fullRefund;
    }

    public BigDecimal priceFactor() {
        return priceFactor;
    }

    public boolean alwaysReceivesFullRefund() {
        return fullRefund;
    }
}
