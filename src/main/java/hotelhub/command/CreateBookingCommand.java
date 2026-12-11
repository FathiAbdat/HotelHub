package hotelhub.command;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingBuilder;
import hotelhub.service.BookingService;

import java.util.Objects;

public final class CreateBookingCommand implements Command {
    private final BookingService service;
    private final BookingBuilder builder;
    private Booking booking;

    public CreateBookingCommand(BookingService service, BookingBuilder builder) {
        this.service = Objects.requireNonNull(service, "service");
        this.builder = Objects.requireNonNull(builder, "builder");
    }

    @Override public String name() { return "CreateBooking"; }
    @Override public void execute() {
        if (booking == null) {
            booking = service.createBooking(builder);
        } else {
            service.restoreNewBooking(booking);
        }
    }
    @Override public void undo() { service.removeNewBooking(booking.id()); }
    public Booking booking() { return booking; }
}
