package hotelhub.booking;

import hotelhub.model.Money;
import hotelhub.pricing.RefundPolicy;

import java.time.LocalDate;

public final class PendingState implements BookingState {
    public static final PendingState INSTANCE = new PendingState();
    private PendingState() { }

    @Override public BookingStatus status() { return BookingStatus.PENDING; }
    @Override public void ensurePaymentAllowed(Booking booking) { }
    @Override public void pay(Booking booking) { booking.transitionTo(ConfirmedState.INSTANCE); }
    @Override public Money refundForCancellation(Booking booking, RefundPolicy policy, LocalDate date) {
        return Money.ZERO;
    }
    @Override public void cancel(Booking booking) { booking.transitionTo(CancelledState.INSTANCE); }
    @Override public boolean canRemoveAsNewBooking() { return true; }
}
