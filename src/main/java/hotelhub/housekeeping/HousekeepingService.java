package hotelhub.housekeeping;

import hotelhub.exception.EntityNotFoundException;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.model.RoomStatus;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class HousekeepingService {
    private final Clock clock;
    private final List<HousekeepingTask> tasks = new ArrayList<>();

    public HousekeepingService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void createTask(hotelhub.booking.Booking booking) {
        boolean exists = tasks.stream().anyMatch(task -> task.bookingId().equals(booking.id())
                && task.status() == HousekeepingTaskStatus.OPEN);
        if (!exists) {
            tasks.add(new HousekeepingTask(booking.id(), booking.room(), Instant.now(clock)));
        }
    }

    public void removeOpenTask(UUID bookingId) {
        tasks.removeIf(task -> task.bookingId().equals(bookingId)
                && task.status() == HousekeepingTaskStatus.OPEN);
    }

    public void markRoomClean(UUID taskId) {
        HousekeepingTask task = tasks.stream()
                .filter(candidate -> candidate.id().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Housekeeping task not found: " + taskId));
        if (task.status() != HousekeepingTaskStatus.OPEN) {
            throw new InvalidStateTransitionException("Housekeeping task is already completed");
        }
        if (task.room().status() != RoomStatus.DIRTY) {
            throw new InvalidStateTransitionException("Room " + task.room().number() + " is not DIRTY");
        }
        task.room().markAvailable();
        task.complete();
    }

    public List<HousekeepingTask> tasks() {
        return Collections.unmodifiableList(new ArrayList<>(tasks));
    }
}
