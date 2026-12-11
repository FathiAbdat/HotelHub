package hotelhub.model;

import hotelhub.exception.InvalidBookingException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public final class DateRange {
    private final LocalDate checkIn;
    private final LocalDate checkOut;

    public DateRange(LocalDate checkIn, LocalDate checkOut) {
        this.checkIn = Objects.requireNonNull(checkIn, "checkIn");
        this.checkOut = Objects.requireNonNull(checkOut, "checkOut");
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidBookingException("Check-out must be after check-in");
        }
    }

    public LocalDate checkIn() {
        return checkIn;
    }

    public LocalDate checkOut() {
        return checkOut;
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }

    public long nightsWithin(LocalDate firstDay, LocalDate dayAfterLast) {
        LocalDate start = checkIn.isAfter(firstDay) ? checkIn : firstDay;
        LocalDate end = checkOut.isBefore(dayAfterLast) ? checkOut : dayAfterLast;
        return end.isAfter(start) ? ChronoUnit.DAYS.between(start, end) : 0;
    }

    @Override
    public String toString() {
        return checkIn + " to " + checkOut;
    }
}
