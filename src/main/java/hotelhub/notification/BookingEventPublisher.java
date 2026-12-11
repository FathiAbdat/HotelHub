package hotelhub.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class BookingEventPublisher {
    private final List<BookingEventListener> listeners = new ArrayList<>();

    public BookingEventPublisher addListener(BookingEventListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
        return this;
    }

    public void publish(BookingEvent event) {
        List.copyOf(listeners).forEach(listener -> listener.onBookingEvent(event));
    }
}
