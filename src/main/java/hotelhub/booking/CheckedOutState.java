package hotelhub.booking;

public final class CheckedOutState implements BookingState {
    public static final CheckedOutState INSTANCE = new CheckedOutState();
    private CheckedOutState() { }

    @Override public BookingStatus status() { return BookingStatus.CHECKED_OUT; }
    @Override public boolean canUndoCheckOut() { return true; }
}
