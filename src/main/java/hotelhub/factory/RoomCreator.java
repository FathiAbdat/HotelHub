package hotelhub.factory;

import hotelhub.model.Room;
import hotelhub.model.RoomStatus;

/** Factory Method participant: subclasses decide which concrete Room to create. */
public abstract class RoomCreator {
    public final Room create(int number, RoomStatus status) {
        return createRoom(number, status);
    }

    protected abstract Room createRoom(int number, RoomStatus status);
}
