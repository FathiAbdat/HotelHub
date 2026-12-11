package hotelhub.pricing;

import hotelhub.booking.Booking;
import hotelhub.model.Money;

import java.time.LocalDate;

public interface RefundPolicy {
    Money calculate(Booking booking, LocalDate cancellationDate);
    String name();
}
