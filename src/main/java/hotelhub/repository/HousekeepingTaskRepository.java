package hotelhub.repository;

import hotelhub.housekeeping.HousekeepingTask;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HousekeepingTaskRepository {
    void save(HousekeepingTask task);
    Optional<HousekeepingTask> findById(UUID id);
    List<HousekeepingTask> findAll();
    void delete(UUID id);
}
