package hotelhub.model;

import hotelhub.exception.RoomNotAvailableException;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Room {
    private final int number;
    private RoomStatus status;

    protected Room(int number, RoomStatus status) {
        if (number <= 0) {
            throw new IllegalArgumentException("Room number must be positive");
        }
        this.number = number;
        this.status = Objects.requireNonNull(status, "status");
    }

    public final int number() { return number; }
    public final RoomStatus status() { return status; }
    public abstract String type();
    public abstract BigDecimal chargeFor(DateRange dates);

    public final void ensureReservable() {
        if (!status.acceptsReservations()) {
            throw new RoomNotAvailableException("Room " + number + " is under maintenance");
        }
    }

    public final void ensureReadyForCheckIn() {
        if (!status.permitsCheckIn()) {
            throw new RoomNotAvailableException("Room " + number + " is " + status + " and cannot be checked into");
        }
    }

    public final void markOccupied() { status = RoomStatus.OCCUPIED; }
    public final void markDirty() { status = RoomStatus.DIRTY; }
    public final void markAvailable() { status = RoomStatus.AVAILABLE; }
    public final void markMaintenance() { status = RoomStatus.MAINTENANCE; }

    public final void restoreStatus(RoomStatus previousStatus) {
        status = Objects.requireNonNull(previousStatus, "previousStatus");
    }

    @Override
    public String toString() {
        return number + " (" + type() + ", " + status + ")";
    }
}
