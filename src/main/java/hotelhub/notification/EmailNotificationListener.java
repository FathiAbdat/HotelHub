package hotelhub.notification;

public final class EmailNotificationListener implements BookingEventListener {
    private int sentCount;

    @Override public void onBookingEvent(BookingEvent event) {
        sentCount++;
        System.out.printf("[EMAIL] To: %s | Booking %s | %s%n",
                event.booking().guest().email(), event.booking().id(), event.message());
    }

    public int sentCount() { return sentCount; }
}
