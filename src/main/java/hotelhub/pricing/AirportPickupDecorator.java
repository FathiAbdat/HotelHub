package hotelhub.pricing;

import java.math.BigDecimal;

public final class AirportPickupDecorator extends PriceDecorator {
    private static final BigDecimal ONE_TIME_CHARGE = new BigDecimal("20.00");

    public AirportPickupDecorator(PriceCalculator delegate) { super(delegate); }
    @Override public BigDecimal calculate() { return delegate.calculate().add(ONE_TIME_CHARGE); }
}
