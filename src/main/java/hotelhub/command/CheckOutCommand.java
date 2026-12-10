package hotelhub.command;

import hotelhub.service.BookingService;

import java.util.Objects;
import java.util.UUID;

public final class CheckOutCommand implements Command {
    private final BookingService service;
    private final UUID bookingId;

    public CheckOutCommand(BookingService service, UUID bookingId) {
        this.service = Objects.requireNonNull(service, "service");
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
    }

    @Override public String name() { return "CheckOut"; }
    @Override public void execute() { service.checkOut(bookingId); }
    @Override public void undo() { service.undoCheckOut(bookingId); }
}
