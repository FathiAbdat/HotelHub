package hotelhub.pricing;

import java.math.BigDecimal;

public final class LateCheckoutDecorator extends PriceDecorator {
    private static final BigDecimal ONE_TIME_CHARGE = new BigDecimal("25.00");

    public LateCheckoutDecorator(PriceCalculator delegate) { super(delegate); }
    @Override public BigDecimal calculate() { return delegate.calculate().add(ONE_TIME_CHARGE); }
}
