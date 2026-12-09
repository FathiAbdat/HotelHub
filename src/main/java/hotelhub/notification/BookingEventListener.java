package hotelhub.notification;

@FunctionalInterface
public interface BookingEventListener {
    void onBookingEvent(BookingEvent event);
}
