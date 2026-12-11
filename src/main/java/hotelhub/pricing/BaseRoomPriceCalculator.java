package hotelhub.pricing;

import hotelhub.model.DateRange;
import hotelhub.model.Room;

import java.math.BigDecimal;
import java.util.Objects;

public final class BaseRoomPriceCalculator implements PriceCalculator {
    private final Room room;
    private final DateRange dates;

    public BaseRoomPriceCalculator(Room room, DateRange dates) {
        this.room = Objects.requireNonNull(room, "room");
        this.dates = Objects.requireNonNull(dates, "dates");
    }

    @Override public BigDecimal calculate() { return room.chargeFor(dates); }
}
