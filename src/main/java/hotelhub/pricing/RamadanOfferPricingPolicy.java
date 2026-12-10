package hotelhub.pricing;

import java.math.BigDecimal;

public final class RamadanOfferPricingPolicy implements PricingPolicy {
    private static final BigDecimal OFFER_FACTOR = new BigDecimal("0.85");

    @Override public BigDecimal apply(BigDecimal subtotal, PricingContext context) {
        return subtotal.multiply(OFFER_FACTOR);
    }

    @Override public String name() { return "RAMADAN_OFFER"; }
}
