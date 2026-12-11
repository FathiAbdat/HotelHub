package hotelhub.command;

import hotelhub.booking.BookingState;
import hotelhub.model.Money;
import hotelhub.service.BookingService;

import java.util.Objects;
import java.util.UUID;

public final class CancelBookingCommand implements Command {
    private final BookingService service;
    private final UUID bookingId;
    private BookingState previousState;
    private Money refund = Money.ZERO;

    public CancelBookingCommand(BookingService service, UUID bookingId) {
        this.service = Objects.requireNonNull(service, "service");
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
    }

    @Override public String name() { return "CancelBooking"; }
    @Override public void execute() {
        previousState = service.findBooking(bookingId).state();
        refund = service.cancel(bookingId);
    }
    @Override public void undo() { service.undoCancellation(bookingId, previousState); }
    public Money refund() { return refund; }
}
