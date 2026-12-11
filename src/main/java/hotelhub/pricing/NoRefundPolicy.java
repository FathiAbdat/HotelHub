package hotelhub.pricing;

import hotelhub.booking.Booking;
import hotelhub.model.Money;

import java.time.LocalDate;

public final class NoRefundPolicy implements RefundPolicy {
    @Override public Money calculate(Booking booking, LocalDate cancellationDate) { return Money.ZERO; }
    @Override public String name() { return "NO_REFUND"; }
}
