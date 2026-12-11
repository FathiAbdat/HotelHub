package hotelhub.pricing;

import hotelhub.model.DateRange;
import hotelhub.model.Guest;

import java.util.Objects;

public record PricingContext(Guest guest, DateRange dates) {
    public PricingContext {
        Objects.requireNonNull(guest, "guest");
        Objects.requireNonNull(dates, "dates");
    }
}
