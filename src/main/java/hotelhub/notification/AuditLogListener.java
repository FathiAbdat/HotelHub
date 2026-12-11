package hotelhub.notification;

import hotelhub.audit.AuditLog;

import java.util.Objects;

public final class AuditLogListener implements BookingEventListener {
    private final AuditLog auditLog;

    public AuditLogListener(AuditLog auditLog) {
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    @Override public void onBookingEvent(BookingEvent event) {
        auditLog.record("EVENT " + event.type() + " booking=" + event.booking().id()
                + " state=" + event.booking().status());
    }
}
