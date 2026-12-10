package hotelhub.report;

import hotelhub.booking.Booking;
import hotelhub.model.Money;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RoomRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

public final class ReportService {
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final ReportExporter exporter;

    public ReportService(BookingRepository bookingRepository, RoomRepository roomRepository,
                         ReportExporter exporter) {
        this.bookingRepository = Objects.requireNonNull(bookingRepository, "bookingRepository");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository");
        this.exporter = Objects.requireNonNull(exporter, "exporter");
    }

    public MonthlyReport generate(YearMonth month) {
        LocalDate firstDay = month.atDay(1);
        LocalDate dayAfterLast = month.plusMonths(1).atDay(1);
        long bookedNights = bookingRepository.findAll().stream()
                .filter(Booking::countsForOccupancy)
                .mapToLong(booking -> booking.dates().nightsWithin(firstDay, dayAfterLast))
                .sum();
        long availableNights = (long) roomRepository.findAll().size() * month.lengthOfMonth();
        BigDecimal occupancy = availableNights == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(bookedNights)
                    .multiply(new BigDecimal("100"))
                    .divide(BigDecimal.valueOf(availableNights), 2, RoundingMode.HALF_UP);
        Money revenue = bookingRepository.findAll().stream()
                .filter(Booking::wasPaid)
                .map(booking -> booking.total().subtract(booking.refundedAmount()))
                .reduce(Money.ZERO, Money::add);
        return new MonthlyReport(month, occupancy, bookedNights, availableNights, revenue);
    }

    public MonthlyReport generatePrintAndExport(YearMonth month, Path destination) {
        MonthlyReport report = generate(month);
        System.out.print(report.asText());
        exporter.export(report, destination);
        return report;
    }
}
