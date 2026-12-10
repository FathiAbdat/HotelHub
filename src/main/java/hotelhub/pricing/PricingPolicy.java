package hotelhub.pricing;

import java.math.BigDecimal;

public interface PricingPolicy {
    BigDecimal apply(BigDecimal subtotal, PricingContext context);
    String name();
}
