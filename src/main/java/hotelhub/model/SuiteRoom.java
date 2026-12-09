package hotelhub.model;

import java.math.BigDecimal;

public final class SuiteRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("150.00");
    private static final BigDecimal BUTLER_SERVICE = new BigDecimal("30.00");
    private static final BigDecimal WELCOME_BASKET = new BigDecimal("25.00");

    public SuiteRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "SUITE"; }
    @Override public BigDecimal chargeFor(DateRange dates) {
        BigDecimal nights = BigDecimal.valueOf(dates.nights());
        return NIGHTLY_RATE.add(BUTLER_SERVICE).multiply(nights).add(WELCOME_BASKET);
    }
}
