package hotelhub.notification;

import java.io.PrintStream;
import java.util.Objects;

/** Console simulation; an absent phone number is valid and sends no SMS. */
public final class SmsNotificationListener implements BookingEventListener {
    private final PrintStream output;

    public SmsNotificationListener(PrintStream output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        if (!event.hasPhone()) {
            return;
        }
        output.println("[SMS] To: " + event.phone() + " | " + event.type().description()
                + " | Booking #" + event.bookingId() + " | Room " + event.roomNumber());
    }
}
