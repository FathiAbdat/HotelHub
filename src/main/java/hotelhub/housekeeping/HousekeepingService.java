package hotelhub.housekeeping;

import hotelhub.audit.AuditLog;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntConsumer;

public final class HousekeepingService {
    private final TaskRepository tasks;
    private final IntConsumer markRoomAvailable;
    private final Clock clock;
    private final AuditLog auditLog;

    /**
     * Main supplies roomNumber -> roomRepository.findByNumber(roomNumber)
     * .orElseThrow().markAvailable(), using the room owner's API.
     */
    public HousekeepingService(TaskRepository tasks, IntConsumer markRoomAvailable,
                               Clock clock, AuditLog auditLog) {
        this.tasks = Objects.requireNonNull(tasks, "tasks");
        this.markRoomAvailable = Objects.requireNonNull(markRoomAvailable, "markRoomAvailable");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    public HousekeepingTask createTask(long bookingId, int roomNumber) {
        Optional<HousekeepingTask> existing = tasks.findByBookingId(bookingId);
        if (existing.isPresent()) {
            if (existing.get().roomNumber() != roomNumber) {
                throw new IllegalArgumentException("Booking already has a task for another room");
            }
            return existing.get(); // repeated delivery must not create a second task
        }
        HousekeepingTask task = new HousekeepingTask(tasks.nextId(), bookingId, roomNumber, clock.instant());
        tasks.save(task);
        auditLog.record("Created housekeeping task #" + task.id() + " for room " + roomNumber);
        return task;
    }

    public List<HousekeepingTask> listTasks() {
        return List.copyOf(tasks.findAll());
    }

    public List<HousekeepingTask> listPendingTasks() {
        List<HousekeepingTask> pending = new ArrayList<>();
        for (HousekeepingTask task : tasks.findAll()) {
            if (!task.isCompleted()) {
                pending.add(task);
            }
        }
        return List.copyOf(pending);
    }

    public void completeTask(long taskId) {
        HousekeepingTask task = tasks.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Housekeeping task not found: " + taskId));
        if (task.isCompleted()) {
            throw new IllegalStateException("Housekeeping task #" + taskId + " is already completed");
        }
        // If the room operation fails, keep the task pending so it can be retried.
        markRoomAvailable.accept(task.roomNumber());
        task.complete(clock.instant());
        tasks.save(task);
        auditLog.record("Completed housekeeping task #" + taskId + "; room " + task.roomNumber() + " is AVAILABLE");
    }

    public void markRoomCleaned(int roomNumber) {
        for (HousekeepingTask task : listPendingTasks()) {
            if (task.roomNumber() == roomNumber) {
                completeTask(task.id());
                return;
            }
        }
        throw new IllegalArgumentException("No pending housekeeping task for room " + roomNumber);
    }

    public void removeTaskForBooking(long bookingId) {
        Optional<HousekeepingTask> existing = tasks.findByBookingId(bookingId);
        if (existing.isEmpty()) {
            return;
        }
        HousekeepingTask task = existing.get();
        if (task.isCompleted()) {
            throw new IllegalStateException("Cannot undo check-out: the room has already been cleaned");
        }
        tasks.delete(task.id());
        auditLog.record("Removed housekeeping task #" + task.id() + " after undoing check-out");
    }

    /** Storage contract kept with the housekeeping module's assigned service file. */
    public interface TaskRepository {
        long nextId();
        void save(HousekeepingTask task);
        Optional<HousekeepingTask> findById(long id);
        Optional<HousekeepingTask> findByBookingId(long bookingId);
        List<HousekeepingTask> findAll();
        void delete(long id);
    }

    /** Construct this in Main and pass it to HousekeepingService. */
    public static final class InMemoryTaskRepository implements TaskRepository {
        private final Map<Long, HousekeepingTask> tasks = new LinkedHashMap<>();
        private long nextId = 1;

        @Override
        public long nextId() { return nextId++; }

        @Override
        public void save(HousekeepingTask task) {
            Objects.requireNonNull(task, "task");
            Optional<HousekeepingTask> existing = findByBookingId(task.bookingId());
            if (existing.isPresent() && existing.get().id() != task.id()) {
                throw new IllegalArgumentException("A housekeeping task already exists for this booking");
            }
            tasks.put(task.id(), task);
        }

        @Override
        public Optional<HousekeepingTask> findById(long id) {
            return Optional.ofNullable(tasks.get(id));
        }

        @Override
        public Optional<HousekeepingTask> findByBookingId(long bookingId) {
            return tasks.values().stream().filter(task -> task.bookingId() == bookingId).findFirst();
        }

        @Override
        public List<HousekeepingTask> findAll() { return List.copyOf(tasks.values()); }

        @Override
        public void delete(long id) { tasks.remove(id); }
    }
}
