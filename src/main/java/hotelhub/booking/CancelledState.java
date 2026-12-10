package hotelhub.booking;

public final class CancelledState implements BookingState {
    public static final CancelledState INSTANCE = new CancelledState();
    private CancelledState() { }

    @Override public BookingStatus status() { return BookingStatus.CANCELLED; }
    @Override public boolean blocksAvailability() { return false; }
    @Override public boolean countsForOccupancy() { return false; }
}
