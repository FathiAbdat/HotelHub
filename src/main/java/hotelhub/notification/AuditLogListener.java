package hotelhub.notification;

import hotelhub.audit.AuditLog;
import java.util.Objects;

public final class AuditLogListener implements BookingEventListener {
    private final AuditLog auditLog;

    public AuditLogListener(AuditLog auditLog) {
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    @Override
    public void onBookingEvent(BookingEvent event) {
        Objects.requireNonNull(event, "event");
        auditLog.record("Booking #" + event.bookingId() + " | " + event.type()
                + " | Room " + event.roomNumber() + " | Event time: " + event.occurredAt());
    }
}
