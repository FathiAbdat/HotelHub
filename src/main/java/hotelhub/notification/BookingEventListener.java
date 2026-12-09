package hotelhub.notification;

public interface BookingEventListener {
    void onBookingEvent(BookingEvent event);
}
