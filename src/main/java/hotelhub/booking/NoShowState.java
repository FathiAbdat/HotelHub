package hotelhub.booking;

public final class NoShowState implements BookingState {
    public static final NoShowState INSTANCE = new NoShowState();
    private NoShowState() { }

    @Override public BookingStatus status() { return BookingStatus.NO_SHOW; }
    @Override public boolean blocksAvailability() { return false; }
    @Override public boolean countsForOccupancy() { return false; }
}
