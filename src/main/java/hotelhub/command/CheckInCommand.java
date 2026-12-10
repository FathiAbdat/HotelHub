package hotelhub.command;

import hotelhub.model.RoomStatus;
import hotelhub.service.BookingService;

import java.util.Objects;
import java.util.UUID;

public final class CheckInCommand implements Command {
    private final BookingService service;
    private final UUID bookingId;
    private RoomStatus previousRoomStatus;

    public CheckInCommand(BookingService service, UUID bookingId) {
        this.service = Objects.requireNonNull(service, "service");
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
    }

    @Override public String name() { return "CheckIn"; }
    @Override public void execute() {
        previousRoomStatus = service.findBooking(bookingId).room().status();
        service.checkIn(bookingId);
    }
    @Override public void undo() { service.undoCheckIn(bookingId, previousRoomStatus); }
}
