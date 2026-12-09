package hotelhub.notification;

public enum BookingEventType {
    CREATED("Booking created"),
    CONFIRMED("Booking confirmed"),
    CHECKED_IN("Guest checked in"),
    CHECKED_OUT("Guest checked out"),
    CANCELLED("Booking cancelled"),
    NO_SHOW("Booking marked as no-show"),
    CHECK_IN_UNDONE("Check-in undone"),
    CHECK_OUT_UNDONE("Check-out undone"),
    CANCELLATION_UNDONE("Cancellation undone"),
    CREATION_UNDONE("Booking creation undone");

    private final String description;

    BookingEventType(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
