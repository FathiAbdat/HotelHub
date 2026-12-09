package hotelhub.notification;

import java.time.Instant;
import java.util.Objects;

/**
 * A snapshot of the booking information needed by listeners.
 * The booking service supplies these values after a successful state change.
 * Keeping values here avoids a dependency on a mutable Booking implementation.
 */
public record BookingEvent(BookingEventType type, long bookingId, int roomNumber,
                           String guestName, String email, String phone,
                           Instant occurredAt) {
    public BookingEvent {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (bookingId <= 0 || roomNumber <= 0) {
            throw new IllegalArgumentException("Booking ID and room number must be positive");
        }
        if (guestName == null || guestName.isBlank() || email == null || email.isBlank()) {
            throw new IllegalArgumentException("Guest name and email are required for booking events");
        }
        guestName = guestName.trim();
        email = email.trim();
        phone = phone == null ? "" : phone.trim();
    }

    public boolean hasPhone() {
        return !phone.isBlank();
    }
}
