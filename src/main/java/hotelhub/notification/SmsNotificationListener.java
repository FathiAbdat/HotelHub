package hotelhub.notification;

public final class SmsNotificationListener implements BookingEventListener {
    private int sentCount;

    @Override public void onBookingEvent(BookingEvent event) {
        event.booking().guest().phoneNumber().ifPresent(phone -> {
            sentCount++;
            System.out.printf("[SMS] To: %s | Booking %s | %s%n",
                    phone, event.booking().id(), event.message());
        });
    }

    public int sentCount() { return sentCount; }
}
