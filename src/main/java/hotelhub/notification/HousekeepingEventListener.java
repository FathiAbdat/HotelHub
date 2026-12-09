package hotelhub.notification;

import hotelhub.housekeeping.HousekeepingService;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class HousekeepingEventListener implements BookingEventListener {
    private final Map<BookingEventType, Consumer<BookingEvent>> handlers;

    public HousekeepingEventListener(HousekeepingService housekeeping) {
        Objects.requireNonNull(housekeeping, "housekeeping");
        handlers = Map.of(
                BookingEventType.CHECKED_OUT,
                event -> housekeeping.createTask(event.bookingId(), event.roomNumber()),
                BookingEventType.CHECK_OUT_UNDONE,
                event -> housekeeping.removeTaskForBooking(event.bookingId()));
    }

    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        handlers.getOrDefault(event.type(), ignored -> { }).accept(event);
    }
}
