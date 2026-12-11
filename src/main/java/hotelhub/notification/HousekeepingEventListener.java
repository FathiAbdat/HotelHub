package hotelhub.notification;

import hotelhub.housekeeping.HousekeepingService;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class HousekeepingEventListener implements BookingEventListener {
    private final Map<BookingEventType, Consumer<BookingEvent>> handlers =
            new EnumMap<>(BookingEventType.class);

    public HousekeepingEventListener(HousekeepingService service) {
        HousekeepingService value = Objects.requireNonNull(service, "service");
        handlers.put(BookingEventType.CHECKED_OUT, event -> value.createTask(event.booking()));
        handlers.put(BookingEventType.CHECK_OUT_UNDONE,
                event -> value.removeOpenTask(event.booking().id()));
    }

    @Override public void onBookingEvent(BookingEvent event) {
        handlers.getOrDefault(event.type(), ignored -> { }).accept(event);
    }
}
