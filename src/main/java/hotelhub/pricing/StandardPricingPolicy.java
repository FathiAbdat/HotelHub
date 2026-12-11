package hotelhub.pricing;

import java.math.BigDecimal;

public final class StandardPricingPolicy implements PricingPolicy {
    private static final BigDecimal SUMMER_FACTOR = new BigDecimal("1.20");
    private static final BigDecimal LONG_STAY_FACTOR = new BigDecimal("0.90");

    @Override
    public BigDecimal apply(BigDecimal subtotal, PricingContext context) {
        BigDecimal running = subtotal;
        int month = context.dates().checkIn().getMonthValue();
        if (month == 7 || month == 8) {
            running = running.multiply(SUMMER_FACTOR);
        }
        if (context.dates().nights() >= 7) {
            running = running.multiply(LONG_STAY_FACTOR);
        }
        return running.multiply(context.guest().membershipLevel().priceFactor());
    }

    @Override public String name() { return "STANDARD"; }
}
