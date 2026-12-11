package hotelhub.repository;

import hotelhub.booking.Booking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryBookingRepository implements BookingRepository {
    private final Map<UUID, Booking> bookings = new LinkedHashMap<>();

    @Override public void save(Booking booking) { bookings.put(booking.id(), booking); }
    @Override public Optional<Booking> findById(UUID id) { return Optional.ofNullable(bookings.get(id)); }
    @Override public List<Booking> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(bookings.values()));
    }
    @Override public void delete(UUID id) { bookings.remove(id); }
}
