package hotelhub.repository;

import hotelhub.booking.Booking;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository {
    void save(Booking booking);
    Optional<Booking> findById(UUID id);
    List<Booking> findAll();
    void delete(UUID id);
}
