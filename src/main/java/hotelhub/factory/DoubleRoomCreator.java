package hotelhub.factory;

import hotelhub.model.DoubleRoom;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;

public final class DoubleRoomCreator extends RoomCreator {
    @Override protected Room createRoom(int number, RoomStatus status) {
        return new DoubleRoom(number, status);
    }
}
