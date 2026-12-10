package hotelhub.report;

import hotelhub.model.Money;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

public record MonthlyReport(YearMonth month, BigDecimal occupancyRatePercent,
                            long bookedRoomNights, long availableRoomNights, Money revenue) {
    public MonthlyReport {
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(occupancyRatePercent, "occupancyRatePercent");
        Objects.requireNonNull(revenue, "revenue");
    }

    public String asText() {
        return "MONTHLY REPORT - " + month + System.lineSeparator()
                + "Booked room-nights: " + bookedRoomNights + System.lineSeparator()
                + "Available room-nights: " + availableRoomNights + System.lineSeparator()
                + "Occupancy rate: " + occupancyRatePercent.toPlainString() + "%" + System.lineSeparator()
                + "Revenue: " + revenue + " USD" + System.lineSeparator();
    }
}
