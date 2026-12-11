package hotelhub.factory;

import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.model.SuiteRoom;

public final class SuiteRoomCreator extends RoomCreator {
    @Override protected Room createRoom(int number, RoomStatus status) {
        return new SuiteRoom(number, status);
    }
}
