package hotelhub.repository;

import hotelhub.model.Room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    void save(Room room);
    Optional<Room> findByNumber(int roomNumber);
    List<Room> findAll();
}
