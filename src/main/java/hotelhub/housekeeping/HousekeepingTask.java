package hotelhub.housekeeping;

import hotelhub.model.Room;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class HousekeepingTask {
    private final UUID id = UUID.randomUUID();
    private final UUID bookingId;
    private final Room room;
    private final Instant createdAt;
    private HousekeepingTaskStatus status = HousekeepingTaskStatus.OPEN;

    public HousekeepingTask(UUID bookingId, Room room, Instant createdAt) {
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
        this.room = Objects.requireNonNull(room, "room");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public UUID id() { return id; }
    public UUID bookingId() { return bookingId; }
    public Room room() { return room; }
    public Instant createdAt() { return createdAt; }
    public HousekeepingTaskStatus status() { return status; }
    public void complete() { status = HousekeepingTaskStatus.COMPLETED; }

    @Override public String toString() {
        return id + " | room " + room.number() + " | " + status;
    }
}
