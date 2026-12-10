package hotelhub.booking;

import hotelhub.exception.InvalidBookingException;
import hotelhub.model.DateRange;
import hotelhub.model.Guest;
import hotelhub.model.Money;
import hotelhub.model.Room;
import hotelhub.pricing.AirportPickupDecorator;
import hotelhub.pricing.BaseRoomPriceCalculator;
import hotelhub.pricing.ExtraBedDecorator;
import hotelhub.pricing.LateCheckoutDecorator;
import hotelhub.pricing.PriceCalculator;
import hotelhub.pricing.PricingContext;
import hotelhub.pricing.PricingPolicy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class BookingBuilder {
    private static final BigDecimal VAT_FACTOR = new BigDecimal("1.16");
    private final PricingPolicy pricingPolicy;
    private Guest guest;
    private Room room;
    private DateRange dates;
    private boolean extraBed;
    private boolean airportPickup;
    private boolean lateCheckout;
    private String specialRequests = "";

    public BookingBuilder(PricingPolicy pricingPolicy) {
        this.pricingPolicy = Objects.requireNonNull(pricingPolicy, "pricingPolicy");
    }

    public BookingBuilder guest(Guest guest) { this.guest = guest; return this; }
    public BookingBuilder room(Room room) { this.room = room; return this; }
    public BookingBuilder dates(DateRange dates) { this.dates = dates; return this; }
    public BookingBuilder withExtraBed() { this.extraBed = true; return this; }
    public BookingBuilder withAirportPickup() { this.airportPickup = true; return this; }
    public BookingBuilder withLateCheckout() { this.lateCheckout = true; return this; }
    public BookingBuilder specialRequests(String value) { this.specialRequests = value; return this; }

    public Booking build() {
        validateRequiredFields();
        PriceCalculator calculator = new BaseRoomPriceCalculator(room, dates);
        List<String> extras = new ArrayList<>();
        if (extraBed) {
            calculator = new ExtraBedDecorator(calculator, dates.nights());
            extras.add("EXTRA_BED");
        }
        if (airportPickup) {
            calculator = new AirportPickupDecorator(calculator);
            extras.add("AIRPORT_PICKUP");
        }
        if (lateCheckout) {
            calculator = new LateCheckoutDecorator(calculator);
            extras.add("LATE_CHECKOUT");
        }
        BigDecimal subtotal = calculator.calculate();
        BigDecimal adjusted = pricingPolicy.apply(subtotal, new PricingContext(guest, dates));
        Money total = Money.from(adjusted.multiply(VAT_FACTOR));
        return new Booking(guest, room, dates, total, pricingPolicy.name(), extras, specialRequests);
    }

    private void validateRequiredFields() {
        if (guest == null) throw new InvalidBookingException("Guest is required");
        if (room == null) throw new InvalidBookingException("Room is required");
        if (dates == null) throw new InvalidBookingException("Check-in and check-out dates are required");
    }
}
