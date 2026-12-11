package hotelhub.repository;

import hotelhub.housekeeping.HousekeepingTask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryHousekeepingTaskRepository implements HousekeepingTaskRepository {
    private final Map<UUID, HousekeepingTask> tasks = new LinkedHashMap<>();

    @Override public void save(HousekeepingTask task) {
        HousekeepingTask value = Objects.requireNonNull(task, "task");
        tasks.put(value.id(), value);
    }
    @Override public Optional<HousekeepingTask> findById(UUID id) {
        return Optional.ofNullable(tasks.get(id));
    }
    @Override public List<HousekeepingTask> findAll() {
        return List.copyOf(tasks.values());
    }
    @Override public void delete(UUID id) { tasks.remove(id); }
}
