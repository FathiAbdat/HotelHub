package hotelhub.factory;

import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.model.SingleRoom;

public final class SingleRoomCreator extends RoomCreator {
    @Override protected Room createRoom(int number, RoomStatus status) {
        return new SingleRoom(number, status);
    }
}
