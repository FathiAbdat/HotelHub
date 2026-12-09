package hotelhub.notification;

import java.io.PrintStream;
import java.util.Objects;

/** Console simulation of email delivery. */
public final class EmailNotificationListener implements BookingEventListener {
    private final PrintStream output;

    public EmailNotificationListener(PrintStream output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        output.println("[EMAIL] To: " + event.email() + " | Dear " + event.guestName()
                + ", " + event.type().description() + " | Booking #" + event.bookingId()
                + " | Room " + event.roomNumber());
    }
}
