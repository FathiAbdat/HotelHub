package hotelhub.model;

public enum RoomStatus {
    AVAILABLE(true, true),
    OCCUPIED(true, false),
    DIRTY(true, false),
    MAINTENANCE(false, false);

    private final boolean acceptsReservations;
    private final boolean permitsCheckIn;

    RoomStatus(boolean acceptsReservations, boolean permitsCheckIn) {
        this.acceptsReservations = acceptsReservations;
        this.permitsCheckIn = permitsCheckIn;
    }

    public boolean acceptsReservations() { return acceptsReservations; }
    public boolean permitsCheckIn() { return permitsCheckIn; }
}
