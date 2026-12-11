package hotelhub.housekeeping;

import hotelhub.exception.EntityNotFoundException;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.model.RoomStatus;
import hotelhub.repository.HousekeepingTaskRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class HousekeepingService {
    private final Clock clock;
    private final HousekeepingTaskRepository taskRepository;

    public HousekeepingService(HousekeepingTaskRepository taskRepository, Clock clock) {
        this.taskRepository = Objects.requireNonNull(taskRepository, "taskRepository");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void createTask(hotelhub.booking.Booking booking) {
        boolean exists = taskRepository.findAll().stream().anyMatch(task -> task.bookingId().equals(booking.id())
                && task.status() == HousekeepingTaskStatus.OPEN);
        if (!exists) {
            taskRepository.save(new HousekeepingTask(booking.id(), booking.room(), Instant.now(clock)));
        }
    }

    public void removeOpenTask(UUID bookingId) {
        taskRepository.findAll().stream()
                .filter(task -> task.bookingId().equals(bookingId)
                        && task.status() == HousekeepingTaskStatus.OPEN)
                .forEach(task -> taskRepository.delete(task.id()));
    }

    public void markRoomClean(UUID taskId) {
        HousekeepingTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Housekeeping task not found: " + taskId));
        if (task.status() != HousekeepingTaskStatus.OPEN) {
            throw new InvalidStateTransitionException("Housekeeping task is already completed");
        }
        if (task.room().status() != RoomStatus.DIRTY) {
            throw new InvalidStateTransitionException("Room " + task.room().number() + " is not DIRTY");
        }
        task.room().markAvailable();
        task.complete();
        taskRepository.save(task);
    }

    public List<HousekeepingTask> tasks() {
        return taskRepository.findAll();
    }
}
