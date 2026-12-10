package hotelhub.booking;

public final class CheckedInState implements BookingState {
    public static final CheckedInState INSTANCE = new CheckedInState();
    private CheckedInState() { }

    @Override public BookingStatus status() { return BookingStatus.CHECKED_IN; }
    @Override public void checkOut(Booking booking) { booking.transitionTo(CheckedOutState.INSTANCE); }
    @Override public boolean canUndoCheckIn() { return true; }
}
