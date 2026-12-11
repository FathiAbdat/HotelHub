package hotelhub.service;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingBuilder;
import hotelhub.booking.BookingState;
import hotelhub.booking.CheckedInState;
import hotelhub.booking.ConfirmedState;
import hotelhub.exception.EntityNotFoundException;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.exception.UndoNotAllowedException;
import hotelhub.model.Money;
import hotelhub.model.Room;
import hotelhub.model.RoomStatus;
import hotelhub.notification.BookingEvent;
import hotelhub.notification.BookingEventPublisher;
import hotelhub.notification.BookingEventType;
import hotelhub.payment.PaymentConfiguration;
import hotelhub.payment.PaymentGateway;
import hotelhub.payment.PaymentGatewayRegistry;
import hotelhub.payment.PaymentReceipt;
import hotelhub.pricing.PricingPolicyContext;
import hotelhub.pricing.RefundPolicy;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.RoomRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class BookingService {
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final PricingPolicyContext pricingPolicies;
    private final PaymentConfiguration paymentConfiguration;
    private final PaymentGatewayRegistry paymentGateways;
    private final RefundPolicy refundPolicy;
    private final BookingEventPublisher events;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, RoomRepository roomRepository,
                          PricingPolicyContext pricingPolicies, PaymentConfiguration paymentConfiguration,
                          PaymentGatewayRegistry paymentGateways, RefundPolicy refundPolicy,
                          BookingEventPublisher events, Clock clock) {
        this.bookingRepository = Objects.requireNonNull(bookingRepository, "bookingRepository");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository");
        this.pricingPolicies = Objects.requireNonNull(pricingPolicies, "pricingPolicies");
        this.paymentConfiguration = Objects.requireNonNull(paymentConfiguration, "paymentConfiguration");
        this.paymentGateways = Objects.requireNonNull(paymentGateways, "paymentGateways");
        this.refundPolicy = Objects.requireNonNull(refundPolicy, "refundPolicy");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public BookingBuilder newBookingBuilder() {
        return new BookingBuilder(pricingPolicies.activePolicy());
    }

    public Booking createBooking(BookingBuilder builder) {
        Booking booking = Objects.requireNonNull(builder, "builder").build();
        booking.room().ensureReservable();
        ensureRoomAvailable(booking);
        bookingRepository.save(booking);
        publish(BookingEventType.BOOKING_CREATED, booking, "Booking created and is PENDING");
        return booking;
    }

    /** Restore a removed creation without changing its identity or stored quote. */
    public void restoreNewBooking(Booking booking) {
        Objects.requireNonNull(booking, "booking");
        if (!booking.state().canRemoveAsNewBooking()) {
            throw new InvalidStateTransitionException("Only a removed PENDING booking can be restored");
        }
        if (bookingRepository.findById(booking.id()).isPresent()) {
            throw new InvalidStateTransitionException("Booking already exists: " + booking.id());
        }
        booking.room().ensureReservable();
        ensureRoomAvailable(booking);
        bookingRepository.save(booking);
        publish(BookingEventType.BOOKING_CREATED, booking, "Booking creation redone; original booking restored as PENDING");
    }

    public void pay(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        booking.ensurePaymentAllowed();
        PaymentGateway gateway = paymentConfiguration.activeGateway();
        PaymentReceipt receipt = gateway.charge(booking.total(), "USD", booking.id().toString());
        booking.confirmPayment(receipt);
        publish(BookingEventType.PAYMENT_CONFIRMED, booking, "Payment accepted; booking CONFIRMED");
    }

    public void checkIn(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        if (!LocalDate.now(clock).equals(booking.dates().checkIn())) {
            throw new InvalidStateTransitionException("Check-in is allowed only on " + booking.dates().checkIn());
        }
        booking.room().ensureReadyForCheckIn();
        booking.checkIn();
        booking.room().markOccupied();
        publish(BookingEventType.CHECKED_IN, booking, "Guest checked in; room OCCUPIED");
    }

    public void checkOut(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        booking.checkOut();
        booking.room().markDirty();
        publish(BookingEventType.CHECKED_OUT, booking, "Guest checked out; room DIRTY");
    }

    public Money cancel(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        Money refund = booking.refundForCancellation(refundPolicy, LocalDate.now(clock));
        boolean refundPaid = refund.isPositive();
        if (refundPaid) {
            PaymentReceipt receipt = booking.paymentReceipt().orElseThrow(() ->
                    new InvalidStateTransitionException("Confirmed booking has no payment receipt"));
            paymentGateways.find(receipt.gatewayId()).refund(receipt, refund);
        }
        booking.cancel(refund, refundPaid);
        publish(BookingEventType.CANCELLED, booking, "Booking CANCELLED; refund=" + refund + " USD");
        return refund;
    }

    public void markNoShow(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        if (LocalDate.now(clock).isBefore(booking.dates().checkIn())) {
            throw new InvalidStateTransitionException("No-show can be marked only on or after check-in date");
        }
        booking.markNoShow();
        publish(BookingEventType.NO_SHOW, booking, "Booking marked NO_SHOW; no refund");
    }

    public void removeNewBooking(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        if (!booking.state().canRemoveAsNewBooking()) {
            throw new UndoNotAllowedException("A created booking can be undone only while PENDING");
        }
        bookingRepository.delete(bookingId);
        publish(BookingEventType.CREATION_UNDONE, booking, "Booking creation undone");
    }

    public void undoCheckIn(UUID bookingId, RoomStatus previousRoomStatus) {
        Booking booking = findBooking(bookingId);
        if (!booking.state().canUndoCheckIn()) {
            throw new UndoNotAllowedException("Check-in can be undone only while the booking is CHECKED_IN");
        }
        booking.restoreForCommand(ConfirmedState.INSTANCE);
        booking.room().restoreStatus(previousRoomStatus);
        publish(BookingEventType.CHECK_IN_UNDONE, booking, "Check-in undone; booking CONFIRMED");
    }

    public void undoCheckOut(UUID bookingId) {
        Booking booking = findBooking(bookingId);
        if (!booking.state().canUndoCheckOut()) {
            throw new UndoNotAllowedException("Check-out can be undone only while the booking is CHECKED_OUT");
        }
        booking.restoreForCommand(CheckedInState.INSTANCE);
        booking.room().markOccupied();
        publish(BookingEventType.CHECK_OUT_UNDONE, booking,
                "Check-out undone; booking CHECKED_IN and room OCCUPIED");
    }

    public void undoCancellation(UUID bookingId, BookingState previousState) {
        Booking booking = findBooking(bookingId);
        if (booking.refundPaid()) {
            throw new UndoNotAllowedException("Cancellation cannot be undone because a refund was already paid");
        }
        booking.room().ensureReservable();
        ensureRoomAvailable(booking);
        booking.restoreForCommand(previousState);
        publish(BookingEventType.CANCELLATION_UNDONE, booking,
                "Cancellation undone; booking restored to " + booking.status());
    }

    public Booking findBooking(UUID bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found: " + bookingId));
    }

    public Room findRoom(int roomNumber) {
        return roomRepository.findByNumber(roomNumber)
                .orElseThrow(() -> new EntityNotFoundException("Room not found: " + roomNumber));
    }

    public List<Booking> bookings() { return bookingRepository.findAll(); }
    public List<Room> rooms() { return roomRepository.findAll(); }

    private void ensureRoomAvailable(Booking candidate) {
        boolean conflict = bookingRepository.findAll().stream()
                .filter(existing -> !existing.id().equals(candidate.id()))
                .filter(Booking::blocksAvailability)
                .filter(existing -> existing.room().number() == candidate.room().number())
                .anyMatch(existing -> existing.dates().overlaps(candidate.dates()));
        if (conflict) {
            throw new RoomNotAvailableException("Room " + candidate.room().number()
                    + " is not available for " + candidate.dates());
        }
    }

    private void publish(BookingEventType type, Booking booking, String message) {
        events.publish(new BookingEvent(type, booking, Instant.now(clock), message));
    }
}
