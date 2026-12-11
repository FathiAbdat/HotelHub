package hotelhub.app;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingBuilder;
import hotelhub.booking.BookingStatus;
import hotelhub.command.CancelBookingCommand;
import hotelhub.command.CheckInCommand;
import hotelhub.command.CheckOutCommand;
import hotelhub.exception.HotelHubException;
import hotelhub.exception.InvalidEmailException;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.PaymentException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.exception.UndoNotAllowedException;
import hotelhub.housekeeping.HousekeepingTask;
import hotelhub.housekeeping.HousekeepingTaskStatus;
import hotelhub.model.DateRange;
import hotelhub.model.Email;
import hotelhub.model.Guest;
import hotelhub.model.MembershipLevel;
import hotelhub.model.RoomStatus;
import hotelhub.pricing.RamadanOfferPricingPolicy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class AcceptanceScenarioRunner {
    private final Path roomsFile;
    private final BiFunction<Path, Clock, HotelHubEnvironment> environmentFactory;
    private int passed;
    private int total;

    public AcceptanceScenarioRunner(
            Path roomsFile,
            BiFunction<Path, Clock, HotelHubEnvironment> environmentFactory) {
        this.roomsFile = roomsFile;
        this.environmentFactory = environmentFactory;
    }

    public boolean runAll() {
        passed = 0;
        total = 0;
        System.out.println("\n=== Appendix A acceptance scenarios ===");
        run("P1", "174.00", this::pricingP1);
        run("P2", "231.42", this::pricingP2);
        run("P3", "1702.56", this::pricingP3);
        run("P4", "266.22", this::pricingP4);
        run("P5", "231.42 (unchanged)", this::pricingP5);

        run("Y1", "Payment succeeds; CONFIRMED", this::paymentY1);
        run("Y2", "Declined; PENDING; clear over-limit message", this::paymentY2);
        run("Y3", "Payment succeeds; CONFIRMED", this::paymentY3);

        run("R1", "174.00", () -> refundP1On(LocalDate.of(2027, 3, 1)));
        run("R2", "87.00", () -> refundP1On(LocalDate.of(2027, 3, 6)));
        run("R3", "0.00", () -> refundP1On(LocalDate.of(2027, 3, 9)));
        run("R4", "1702.56", this::refundR4);
        run("R5", "CANCELLED; refund 0.00", this::refundR5);

        run("L1", "Rejected: room not available", this::lifecycleL1);
        run("L2", "Accepted", this::lifecycleL2);
        run("L3", "Rejected: room under maintenance", this::lifecycleL3);
        run("L4", "Rejected: invalid state transition", this::lifecycleL4);
        run("L5", "CHECKED_OUT; DIRTY; task; notified; audited", this::lifecycleL5);
        run("L6", "AVAILABLE; task COMPLETED", this::lifecycleL6);
        run("L7", "Email sent; no SMS", this::lifecycleL7);
        run("L8", "Rejected: invalid email", this::lifecycleL8);

        run("U1", "CHECKED_IN; OCCUPIED; task removed", this::undoU1);
        run("U2", "CHECKED_OUT; DIRTY; task recreated", this::undoU2);
        run("U3", "Refused: refund already paid", this::undoU3);
        System.out.println("=== Result: " + passed + "/" + total + " scenarios passed ===\n");
        return passed == total;
    }

    private void run(String id, String expected, Supplier<String> scenario) {
        total++;
        String actual;
        try {
            actual = scenario.get();
        } catch (Throwable throwable) {
            actual = "UNEXPECTED ERROR: " + throwable.getClass().getSimpleName() + ": " + throwable.getMessage();
        }
        boolean ok = expected.equals(actual);
        if (ok) passed++;
        System.out.printf("[%s] %s%n     expected: %s%n     actual  : %s%n",
                ok ? "PASS" : "FAIL", id, expected, actual);
    }

    private String pricingP1() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        return create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { }).total().toString();
    }

    private String pricingP2() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 11, 1));
        return create(env, MembershipLevel.SILVER, 201,
                LocalDate.of(2027, 11, 5), LocalDate.of(2027, 11, 7),
                BookingBuilder::withExtraBed).total().toString();
    }

    private String pricingP3() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 6, 1));
        return create(env, MembershipLevel.GOLD, 301,
                LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 9),
                builder -> builder.withAirportPickup().withLateCheckout()).total().toString();
    }

    private String pricingP4() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 2, 1));
        env.pricingPolicies().switchTo(new RamadanOfferPricingPolicy());
        return create(env, MembershipLevel.REGULAR, 201,
                LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 18), ignored -> { }).total().toString();
    }

    private String pricingP5() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 11, 1));
        Booking booking = create(env, MembershipLevel.SILVER, 201,
                LocalDate.of(2027, 11, 5), LocalDate.of(2027, 11, 7),
                BookingBuilder::withExtraBed);
        env.pricingPolicies().switchTo(new RamadanOfferPricingPolicy());
        return booking.total() + " (unchanged)";
    }

    private String paymentY1() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        env.bookings().pay(booking.id());
        return "Payment succeeds; " + booking.status();
    }

    private String paymentY2() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 10, 1));
        env.paymentConfiguration().switchTo(env.globalPay());
        Booking booking = create(env, MembershipLevel.REGULAR, 301,
                LocalDate.of(2027, 11, 1), LocalDate.of(2027, 11, 21), ignored -> { });
        try {
            env.bookings().pay(booking.id());
            return "Payment unexpectedly succeeded";
        } catch (PaymentException exception) {
            boolean clear = exception.getMessage().toLowerCase().contains("over limit");
            return "Declined; " + booking.status() + "; "
                    + (clear ? "clear over-limit message" : "unclear message");
        }
    }

    private String paymentY3() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 10, 1));
        env.paymentConfiguration().switchTo(env.globalPay());
        Booking booking = create(env, MembershipLevel.REGULAR, 301,
                LocalDate.of(2027, 11, 1), LocalDate.of(2027, 11, 21), ignored -> { });
        try { env.bookings().pay(booking.id()); } catch (PaymentException ignored) { }
        env.paymentConfiguration().switchTo(env.payFast());
        env.bookings().pay(booking.id());
        return "Payment succeeds; " + booking.status();
    }

    private String refundP1On(LocalDate cancellationDate) {
        HotelHubEnvironment env = environment(cancellationDate);
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        env.bookings().pay(booking.id());
        return env.bookings().cancel(booking.id()).toString();
    }

    private String refundR4() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 6, 30));
        Booking booking = create(env, MembershipLevel.GOLD, 301,
                LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 9),
                builder -> builder.withAirportPickup().withLateCheckout());
        env.bookings().pay(booking.id());
        return env.bookings().cancel(booking.id()).toString();
    }

    private String refundR5() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        env.bookings().cancel(booking.id());
        return booking.status() + "; refund " + booking.refundedAmount();
    }

    private String lifecycleL1() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        create(env, MembershipLevel.REGULAR, 201,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        try {
            create(env, MembershipLevel.REGULAR, 201,
                    LocalDate.of(2027, 3, 12), LocalDate.of(2027, 3, 14), ignored -> { });
            return "Accepted unexpectedly";
        } catch (RoomNotAvailableException exception) {
            return "Rejected: room not available";
        }
    }

    private String lifecycleL2() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        create(env, MembershipLevel.REGULAR, 201,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        create(env, MembershipLevel.REGULAR, 201,
                LocalDate.of(2027, 3, 13), LocalDate.of(2027, 3, 15), ignored -> { });
        return "Accepted";
    }

    private String lifecycleL3() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        try {
            create(env, MembershipLevel.REGULAR, 302,
                    LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 12), ignored -> { });
            return "Accepted unexpectedly";
        } catch (RoomNotAvailableException exception) {
            return "Rejected: room under maintenance";
        }
    }

    private String lifecycleL4() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 10));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        try {
            env.bookings().checkIn(booking.id());
            return "Accepted unexpectedly";
        } catch (InvalidStateTransitionException exception) {
            return "Rejected: invalid state transition";
        }
    }

    private String lifecycleL5() {
        Flow flow = completedFlow();
        boolean taskCreated = flow.env().housekeeping().tasks().stream()
                .anyMatch(task -> task.bookingId().equals(flow.booking().id()));
        boolean notified = flow.env().emailNotifications().sentCount() >= 4
                && flow.env().smsNotifications().sentCount() >= 4;
        boolean audited = flow.env().auditLog().entries().stream()
                .anyMatch(entry -> entry.contains("CHECKED_OUT"));
        return flow.booking().status() + "; " + flow.booking().room().status() + "; "
                + (taskCreated ? "task" : "no task") + "; "
                + (notified ? "notified" : "not notified") + "; "
                + (audited ? "audited" : "not audited");
    }

    private String lifecycleL6() {
        Flow flow = completedFlow();
        HousekeepingTask task = flow.env().housekeeping().tasks().get(0);
        flow.env().housekeeping().markRoomClean(task.id());
        return flow.booking().room().status() + "; task " + task.status();
    }

    private String lifecycleL7() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { }, null);
        env.bookings().pay(booking.id());
        return env.emailNotifications().sentCount() == 2 && env.smsNotifications().sentCount() == 0
                ? "Email sent; no SMS" : "Notification mismatch";
    }

    private String lifecycleL8() {
        try {
            new Email("ahmad.mail.com");
            return "Accepted unexpectedly";
        } catch (InvalidEmailException exception) {
            return "Rejected: invalid email";
        }
    }

    private String undoU1() {
        Flow flow = completedFlowWithCommands();
        flow.env().commands().undo();
        boolean taskRemoved = flow.env().housekeeping().tasks().stream()
                .noneMatch(task -> task.bookingId().equals(flow.booking().id())
                        && task.status() == HousekeepingTaskStatus.OPEN);
        return flow.booking().status() + "; " + flow.booking().room().status() + "; "
                + (taskRemoved ? "task removed" : "task remains");
    }

    private String undoU2() {
        Flow flow = completedFlowWithCommands();
        flow.env().commands().undo();
        flow.env().commands().redo();
        boolean taskCreated = flow.env().housekeeping().tasks().stream()
                .anyMatch(task -> task.bookingId().equals(flow.booking().id())
                        && task.status() == HousekeepingTaskStatus.OPEN);
        return flow.booking().status() + "; " + flow.booking().room().status() + "; "
                + (taskCreated ? "task recreated" : "no task");
    }

    private String undoU3() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 1));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { });
        env.bookings().pay(booking.id());
        env.commands().execute(new CancelBookingCommand(env.bookings(), booking.id()));
        try {
            env.commands().undo();
            return "Undo unexpectedly succeeded";
        } catch (UndoNotAllowedException exception) {
            return "Refused: refund already paid";
        }
    }

    private Flow completedFlow() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 10));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { }, "+970599000000");
        env.bookings().pay(booking.id());
        env.bookings().checkIn(booking.id());
        env.bookings().checkOut(booking.id());
        return new Flow(env, booking);
    }

    private Flow completedFlowWithCommands() {
        HotelHubEnvironment env = environment(LocalDate.of(2027, 3, 10));
        Booking booking = create(env, MembershipLevel.REGULAR, 101,
                LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13), ignored -> { }, "+970599000000");
        env.bookings().pay(booking.id());
        env.commands().execute(new CheckInCommand(env.bookings(), booking.id()));
        env.commands().execute(new CheckOutCommand(env.bookings(), booking.id()));
        return new Flow(env, booking);
    }

    private Booking create(HotelHubEnvironment env, MembershipLevel membership, int roomNumber,
                           LocalDate checkIn, LocalDate checkOut, Consumer<BookingBuilder> extras) {
        return create(env, membership, roomNumber, checkIn, checkOut, extras, "+970599111111");
    }

    private Booking create(HotelHubEnvironment env, MembershipLevel membership, int roomNumber,
                           LocalDate checkIn, LocalDate checkOut, Consumer<BookingBuilder> extras,
                           String phone) {
        Guest guest = new Guest("Acceptance Guest", new Email("guest@example.com"), phone, membership);
        BookingBuilder builder = env.bookings().newBookingBuilder()
                .guest(guest)
                .room(env.bookings().findRoom(roomNumber))
                .dates(new DateRange(checkIn, checkOut));
        extras.accept(builder);
        return env.bookings().createBooking(builder);
    }

    private HotelHubEnvironment environment(LocalDate today) {
        Clock clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return environmentFactory.apply(roomsFile, clock);
    }

    private record Flow(HotelHubEnvironment env, Booking booking) { }
}
