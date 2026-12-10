package hotelhub.model;

import java.math.BigDecimal;

public final class DoubleRoom extends Room {
    private static final BigDecimal NIGHTLY_RATE = new BigDecimal("80.00");
    private static final BigDecimal BREAKFAST_FOR_TWO = new BigDecimal("10.00");

    public DoubleRoom(int number, RoomStatus status) { super(number, status); }
    @Override public String type() { return "DOUBLE"; }
    @Override public BigDecimal chargeFor(DateRange dates) {
        BigDecimal nights = BigDecimal.valueOf(dates.nights());
        return NIGHTLY_RATE.add(BREAKFAST_FOR_TWO).multiply(nights);
    }
}
