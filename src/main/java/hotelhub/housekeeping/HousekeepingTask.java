package hotelhub.housekeeping;

import java.time.Instant;
import java.util.Objects;

public final class HousekeepingTask {
    private final long id;
    private final long bookingId;
    private final int roomNumber;
    private final Instant createdAt;
    private HousekeepingTaskStatus status = HousekeepingTaskStatus.PENDING;
    private Instant completedAt;

    public HousekeepingTask(long id, long bookingId, int roomNumber, Instant createdAt) {
        if (id <= 0 || bookingId <= 0 || roomNumber <= 0) {
            throw new IllegalArgumentException("Task ID, booking ID and room number must be positive");
        }
        this.id = id;
        this.bookingId = bookingId;
        this.roomNumber = roomNumber;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public long id() { return id; }
    public long bookingId() { return bookingId; }
    public int roomNumber() { return roomNumber; }
    public Instant createdAt() { return createdAt; }
    public HousekeepingTaskStatus status() { return status; }
    public Instant completedAt() { return completedAt; }
    public boolean isCompleted() { return status == HousekeepingTaskStatus.COMPLETED; }

    // The service updates the room before marking its task complete.
    void complete(Instant time) {
        if (isCompleted()) {
            throw new IllegalStateException("Housekeeping task #" + id + " is already completed");
        }
        completedAt = Objects.requireNonNull(time, "time");
        status = HousekeepingTaskStatus.COMPLETED;
    }

    @Override
    public String toString() {
        return "Task #" + id + " | Booking #" + bookingId + " | Room " + roomNumber + " | " + status;
    }
}
