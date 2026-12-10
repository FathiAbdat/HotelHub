package hotelhub.booking;

import hotelhub.model.DateRange;
import hotelhub.model.Guest;
import hotelhub.model.Money;
import hotelhub.model.Room;
import hotelhub.payment.PaymentReceipt;
import hotelhub.pricing.RefundPolicy;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Booking {
    private final UUID id;
    private final Guest guest;
    private final Room room;
    private final DateRange dates;
    private final Money total;
    private final String pricingPolicyName;
    private final List<String> extras;
    private final String specialRequests;
    private BookingState state;
    private PaymentReceipt paymentReceipt;
    private Money refundedAmount = Money.ZERO;
    private boolean refundPaid;

    Booking(Guest guest, Room room, DateRange dates, Money total, String pricingPolicyName,
            List<String> extras, String specialRequests) {
        this.id = UUID.randomUUID();
        this.guest = Objects.requireNonNull(guest, "guest");
        this.room = Objects.requireNonNull(room, "room");
        this.dates = Objects.requireNonNull(dates, "dates");
        this.total = Objects.requireNonNull(total, "total");
        this.pricingPolicyName = Objects.requireNonNull(pricingPolicyName, "pricingPolicyName");
        this.extras = List.copyOf(extras);
        this.specialRequests = specialRequests == null ? "" : specialRequests;
        this.state = PendingState.INSTANCE;
    }

    public UUID id() { return id; }
    public Guest guest() { return guest; }
    public Room room() { return room; }
    public DateRange dates() { return dates; }
    public Money total() { return total; }
    public String pricingPolicyName() { return pricingPolicyName; }
    public List<String> extras() { return extras; }
    public String specialRequests() { return specialRequests; }
    public BookingStatus status() { return state.status(); }
    public BookingState state() { return state; }
    public Optional<PaymentReceipt> paymentReceipt() { return Optional.ofNullable(paymentReceipt); }
    public Money refundedAmount() { return refundedAmount; }
    public boolean refundPaid() { return refundPaid; }
    public boolean blocksAvailability() { return state.blocksAvailability(); }
    public boolean countsForOccupancy() { return state.countsForOccupancy(); }
    public boolean wasPaid() { return paymentReceipt != null; }

    public void ensurePaymentAllowed() { state.ensurePaymentAllowed(this); }

    public void confirmPayment(PaymentReceipt receipt) {
        state.pay(this);
        paymentReceipt = Objects.requireNonNull(receipt, "receipt");
    }

    public void checkIn() { state.checkIn(this); }
    public void checkOut() { state.checkOut(this); }

    public Money refundForCancellation(RefundPolicy policy, LocalDate date) {
        return state.refundForCancellation(this, policy, date);
    }

    public void cancel(Money refund, boolean paid) {
        state.cancel(this);
        refundedAmount = Objects.requireNonNull(refund, "refund");
        refundPaid = paid;
    }

    public void markNoShow() { state.markNoShow(this); }

    void transitionTo(BookingState nextState) {
        state = Objects.requireNonNull(nextState, "nextState");
    }

    public void restoreForCommand(BookingState previousState) {
        state = Objects.requireNonNull(previousState, "previousState");
        refundedAmount = Money.ZERO;
        refundPaid = false;
    }

    @Override
    public String toString() {
        return id + " | " + guest.name() + " | room " + room.number() + " | " + dates
                + " | " + status() + " | " + total + " USD";
    }
}
