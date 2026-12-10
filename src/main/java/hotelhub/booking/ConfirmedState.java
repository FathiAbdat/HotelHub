package hotelhub.booking;

import hotelhub.model.Money;
import hotelhub.pricing.RefundPolicy;

import java.time.LocalDate;

public final class ConfirmedState implements BookingState {
    public static final ConfirmedState INSTANCE = new ConfirmedState();
    private ConfirmedState() { }

    @Override public BookingStatus status() { return BookingStatus.CONFIRMED; }
    @Override public void checkIn(Booking booking) { booking.transitionTo(CheckedInState.INSTANCE); }
    @Override public Money refundForCancellation(Booking booking, RefundPolicy policy, LocalDate date) {
        return policy.calculate(booking, date);
    }
    @Override public void cancel(Booking booking) { booking.transitionTo(CancelledState.INSTANCE); }
    @Override public void markNoShow(Booking booking) { booking.transitionTo(NoShowState.INSTANCE); }
}
