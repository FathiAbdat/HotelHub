package hotelhub.booking;

import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.model.Money;
import hotelhub.pricing.RefundPolicy;

import java.time.LocalDate;

public interface BookingState {
    BookingStatus status();

    default void ensurePaymentAllowed(Booking booking) { reject("pay"); }
    default void pay(Booking booking) { reject("pay"); }
    default void checkIn(Booking booking) { reject("check in"); }
    default void checkOut(Booking booking) { reject("check out"); }
    default Money refundForCancellation(Booking booking, RefundPolicy policy, LocalDate date) {
        reject("cancel");
        return Money.ZERO;
    }
    default void cancel(Booking booking) { reject("cancel"); }
    default void markNoShow(Booking booking) { reject("mark no-show"); }

    default boolean blocksAvailability() { return true; }
    default boolean countsForOccupancy() { return true; }
    default boolean canRemoveAsNewBooking() { return false; }
    default boolean canUndoCheckIn() { return false; }
    default boolean canUndoCheckOut() { return false; }

    private void reject(String operation) {
        throw new InvalidStateTransitionException(
                "Cannot " + operation + " a booking in state " + status());
    }
}
