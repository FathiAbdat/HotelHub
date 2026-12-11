package hotelhub.pricing;

import java.math.BigDecimal;

public final class ExtraBedDecorator extends PriceDecorator {
    private static final BigDecimal RATE_PER_NIGHT = new BigDecimal("15.00");
    private final long nights;

    public ExtraBedDecorator(PriceCalculator delegate, long nights) {
        super(delegate);
        if (nights < 0) {
            throw new IllegalArgumentException("Night count must not be negative");
        }
        this.nights = nights;
    }

    @Override public BigDecimal calculate() {
        return delegate.calculate().add(RATE_PER_NIGHT.multiply(BigDecimal.valueOf(nights)));
    }
}
