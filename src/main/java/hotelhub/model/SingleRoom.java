package hotelhub.model;

import java.math.BigDecimal;

public final class SingleRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("50.00");

    public SingleRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "SINGLE"; }
    @Override public BigDecimal chargeFor(DateRange dates) {
        return NIGHTLY_RATE.multiply(BigDecimal.valueOf(dates.nights()));
    }
}
