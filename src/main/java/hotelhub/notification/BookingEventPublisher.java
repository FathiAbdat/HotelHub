package hotelhub.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Main registers the concrete listeners; bookings depend only on this publisher. */
public final class BookingEventPublisher {
    private final List<BookingEventListener> listeners = new ArrayList<>();

    public BookingEventPublisher(List<BookingEventListener> listeners) {
        Objects.requireNonNull(listeners, "listeners");
        for (BookingEventListener listener : listeners) {
            addListener(listener);
        }
    }

    public void addListener(BookingEventListener listener) {
        Objects.requireNonNull(listener, "listener");
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(BookingEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        IllegalStateException failure = null;
        // A snapshot also lets a listener unregister while an event is being delivered.
        for (BookingEventListener listener : List.copyOf(listeners)) {
            try {
                listener.onBookingEvent(event);
            } catch (RuntimeException exception) {
                // One failing listener must not prevent the audit listener from running.
                if (failure == null) {
                    failure = new IllegalStateException("Could not deliver all listeners for booking #"
                            + event.bookingId() + " (" + event.type() + ")");
                }
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    public int listenerCount() {
        return listeners.size();
    }
}
