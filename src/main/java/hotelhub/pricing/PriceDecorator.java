package hotelhub.pricing;

import java.util.Objects;

public abstract class PriceDecorator implements PriceCalculator {
    protected final PriceCalculator delegate;

    protected PriceDecorator(PriceCalculator delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }
}
