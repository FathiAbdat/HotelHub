package hotelhub.notification;

import hotelhub.booking.Booking;

import java.time.Instant;
import java.util.Objects;

public record BookingEvent(BookingEventType type, Booking booking, Instant occurredAt, String message) {
    public BookingEvent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(booking, "booking");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(message, "message");
    }
}
