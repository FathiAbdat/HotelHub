import hotelhub.Main;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.housekeeping.HousekeepingTask;
import hotelhub.housekeeping.HousekeepingTaskStatus;
import hotelhub.repository.InMemoryHousekeepingTaskRepository;
import hotelhub.app.HotelHubEnvironment;
import hotelhub.booking.Booking;
import hotelhub.booking.BookingStatus;
import hotelhub.command.CancelBookingCommand;
import hotelhub.command.CheckInCommand;
import hotelhub.command.CreateBookingCommand;
import hotelhub.exception.InvalidStateTransitionException;
import hotelhub.exception.RoomNotAvailableException;
import hotelhub.model.DateRange;
import hotelhub.model.Email;
import hotelhub.model.Guest;
import hotelhub.model.MembershipLevel;
import hotelhub.pricing.AirportPickupDecorator;
import hotelhub.pricing.ExtraBedDecorator;
import hotelhub.pricing.LateCheckoutDecorator;
import hotelhub.pricing.PriceCalculator;
import hotelhub.pricing.RamadanOfferPricingPolicy;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

public final class RequirementsRegressionTest {
    private static Path rooms;
    private static HotelHubEnvironment env(String today) {
        return Main.createEnvironment(rooms, Clock.fixed(
                LocalDate.parse(today).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }
    private static Booking book(HotelHubEnvironment e, int room, String in, String out) {
        return e.bookings().createBooking(e.bookings().newBookingBuilder()
                .guest(new Guest("Audit guest", new Email("audit@example.com"), null, MembershipLevel.REGULAR))
                .room(e.bookings().findRoom(room))
                .dates(new DateRange(LocalDate.parse(in), LocalDate.parse(out))));
    }
    private static void result(String name, boolean passed, String detail) {
        System.out.println("PROBE " + (passed ? "PASS " : "FAIL ") + name + " | " + detail);
        if (!passed) throw new AssertionError(name + ": " + detail);
    }
    private static CreateBookingCommand creation(HotelHubEnvironment e) {
        return new CreateBookingCommand(e.bookings(), e.bookings().newBookingBuilder()
                .guest(new Guest("Redo guest", new Email("redo@example.com"), null, MembershipLevel.REGULAR))
                .room(e.bookings().findRoom(101))
                .dates(new DateRange(LocalDate.of(2027, 3, 10), LocalDate.of(2027, 3, 13)))
                .withAirportPickup().specialRequests("Quiet room"));
    }

    private static void creationRedoChecks() {
        HotelHubEnvironment sequence = env("2027-03-01");
        CreateBookingCommand create = creation(sequence);
        sequence.commands().execute(create);
        Booking original = create.booking();
        sequence.commands().execute(new CancelBookingCommand(sequence.bookings(), original.id()));
        sequence.commands().undo();
        sequence.commands().undo();
        sequence.commands().redo();
        sequence.commands().redo();
        long redoAuditEntries = sequence.auditLog().entries().stream()
                .filter(line -> line.contains("COMMAND REDO ")).count();
        result("Multi-level create/cancel redo preserves booking identity",
                create.booking() == original
                        && sequence.bookings().findBooking(original.id()) == original
                        && original.status() == BookingStatus.CANCELLED
                        && sequence.bookings().bookings().size() == 1
                        && sequence.commands().undoCount() == 2
                        && sequence.commands().redoCount() == 0 && redoAuditEntries == 2,
                "Original booking=" + original.id() + "; final state=" + original.status());

        HotelHubEnvironment conflict = env("2027-03-01");
        CreateBookingCommand reserved = creation(conflict);
        conflict.commands().execute(reserved);
        Booking removed = reserved.booking();
        conflict.commands().undo();
        Booking replacement = book(conflict, 101, "2027-03-10", "2027-03-13");
        boolean rejected = false;
        try { conflict.commands().redo(); }
        catch (RoomNotAvailableException expected) { rejected = true; }
        boolean intact = rejected && conflict.commands().redoCount() == 1
                && conflict.bookings().bookings().size() == 1
                && conflict.bookings().bookings().get(0) == replacement;
        conflict.bookings().cancel(replacement.id());
        conflict.commands().redo();
        result("Creation redo rejects conflicts and can be retried",
                intact && conflict.bookings().findBooking(removed.id()) == removed,
                "Conflict rejected=" + rejected + "; original identity restored on retry");

        HotelHubEnvironment maintenance = env("2027-03-01");
        CreateBookingCommand closedRoom = creation(maintenance);
        maintenance.commands().execute(closedRoom);
        Booking closed = closedRoom.booking();
        maintenance.commands().undo();
        closed.room().markMaintenance();
        rejected = false;
        try { maintenance.commands().redo(); }
        catch (RoomNotAvailableException expected) { rejected = true; }
        intact = rejected && maintenance.commands().redoCount() == 1
                && maintenance.bookings().bookings().isEmpty();
        closed.room().markAvailable();
        maintenance.commands().redo();
        result("Creation redo revalidates room maintenance",
                intact && maintenance.bookings().findBooking(closed.id()) == closed,
                "Maintenance rejected=" + rejected + "; original identity restored on retry");

        HotelHubEnvironment price = env("2027-03-01");
        CreateBookingCommand priced = creation(price);
        price.commands().execute(priced);
        Booking quoted = priced.booking();
        price.commands().undo();
        price.pricingPolicies().switchTo(new RamadanOfferPricingPolicy());
        price.commands().redo();
        Booking restored = price.bookings().findBooking(quoted.id());
        result("Creation redo preserves the original quote and requests",
                restored == quoted && restored.total().toString().equals("197.20")
                        && restored.pricingPolicyName().equals("STANDARD")
                        && restored.extras().equals(java.util.List.of("AIRPORT_PICKUP"))
                        && restored.specialRequests().equals("Quiet room"),
                "Total=" + restored.total() + "; policy=" + restored.pricingPolicyName());
    }

    private static void housekeepingRepositoryChecks() {
        HotelHubEnvironment e = env("2027-03-10");
        var repository = new InMemoryHousekeepingTaskRepository();
        var task = new HousekeepingTask(java.util.UUID.randomUUID(),
                e.bookings().findRoom(101), java.time.Instant.EPOCH);
        repository.save(task);
        repository.save(task);
        var snapshot = repository.findAll();
        boolean protectedList = false;
        try { snapshot.clear(); }
        catch (UnsupportedOperationException expected) { protectedList = true; }
        boolean found = repository.findById(task.id()).orElseThrow() == task;
        repository.delete(task.id());
        result("Task repository roundtrip, replacement and immutable snapshot",
                found && protectedList && snapshot.size() == 1 && repository.findAll().isEmpty()
                        && repository.findById(task.id()).isEmpty(), "CRUD and snapshot verified");

        Clock clock = Clock.fixed(java.time.Instant.parse("2027-03-10T00:00:00Z"), ZoneOffset.UTC);
        var firstService = new HousekeepingService(repository, clock);
        Booking booking = book(e, 101, "2027-03-10", "2027-03-13");
        firstService.createTask(booking);
        firstService.createTask(booking);
        var secondService = new HousekeepingService(repository, clock);
        HousekeepingTask shared = secondService.tasks().get(0);
        result("Injected task repository survives service recreation and prevents duplicate open tasks",
                repository.findAll().size() == 1 && shared.bookingId().equals(booking.id())
                        && shared.createdAt().equals(clock.instant()), "Shared repository has one task");

        booking.room().markDirty();
        secondService.markRoomClean(shared.id());
        result("Cleaning completion is persisted through the task repository",
                repository.findById(shared.id()).orElseThrow().status() == HousekeepingTaskStatus.COMPLETED
                        && booking.room().status() == hotelhub.model.RoomStatus.AVAILABLE,
                "Task COMPLETED; room AVAILABLE");

        booking.room().markDirty();
        firstService.createTask(booking);
        boolean twoTasks = repository.findAll().size() == 2;
        secondService.removeOpenTask(booking.id());
        result("Checkout undo removes only open tasks from the repository",
                twoTasks && repository.findAll().size() == 1
                        && repository.findById(shared.id()).orElseThrow().status() == HousekeepingTaskStatus.COMPLETED,
                "Completed task retained; open task removed");
    }

    public static void main(String[] args) {
        rooms = Path.of(args[0]);
        HotelHubEnvironment monthly = env("2027-03-01");
        Booking march = book(monthly, 101, "2027-03-10", "2027-03-13");
        monthly.bookings().pay(march.id());
        String aprilRevenue = monthly.reports().generate(YearMonth.of(2027, 4)).revenue().toString();
        result("Revenue scoped to the requested month", aprilRevenue.equals("0.00"),
                "March-only booking; April expected=0.00 actual=" + aprilRevenue);

        HotelHubEnvironment noShow = env("2027-03-10");
        Booking absent = book(noShow, 101, "2027-03-10", "2027-03-13");
        noShow.bookings().pay(absent.id());
        noShow.bookings().markNoShow(absent.id());
        String noShowRevenue = noShow.reports().generate(YearMonth.of(2027, 3)).revenue().toString();
        result("Report revenue respects the specified status list", noShowRevenue.equals("0.00"),
                "Only NO_SHOW booking; expected=0.00 actual=" + noShowRevenue);

        HotelHubEnvironment undo = env("2027-03-01");
        Booking first = book(undo, 201, "2027-03-10", "2027-03-13");
        undo.commands().execute(new CancelBookingCommand(undo.bookings(), first.id()));
        Booking second = book(undo, 201, "2027-03-10", "2027-03-13");
        boolean undoRefused = false;
        try { undo.commands().undo(); }
        catch (RoomNotAvailableException e) { undoRefused = true; }
        boolean overlappingActive = first.blocksAvailability() && second.blocksAvailability()
                && first.dates().overlaps(second.dates());
        result("Cancellation undo preserves the no-overlap rule", undoRefused && !overlappingActive,
                "Cancel A; service creates B for same room/dates; undo A; activeOverlappingBookings="
                + (overlappingActive ? 2 : 1));

        HotelHubEnvironment redo = env("2027-03-10");
        Booking present = book(redo, 101, "2027-03-10", "2027-03-13");
        redo.bookings().pay(present.id());
        redo.commands().execute(new CheckInCommand(redo.bookings(), present.id()));
        redo.commands().undo();
        redo.bookings().markNoShow(present.id());
        int before = redo.commands().redoCount();
        boolean redoRefused = false;
        try { redo.commands().redo(); }
        catch (InvalidStateTransitionException e) { redoRefused = true; }
        int after = redo.commands().redoCount();
        result("Failed redo keeps command history", redoRefused && before == after,
                "redo entries before=" + before + " after rejected redo=" + after);

        HotelHubEnvironment dirty = env("2027-03-10");
        Booking dirtyBooking = book(dirty, 101, "2027-03-10", "2027-03-13");
        dirty.bookings().pay(dirtyBooking.id());
        dirtyBooking.room().markDirty();
        boolean dirtyRefused = false;
        try { dirty.bookings().checkIn(dirtyBooking.id()); }
        catch (RoomNotAvailableException e) { dirtyRefused = true; }
        result("Dirty room check-in refused", dirtyRefused, "Rejected=" + dirtyRefused);

        int[][] orders = {{0,1,2},{0,2,1},{1,0,2},{1,2,0},{2,0,1},{2,1,0}};
        boolean extrasGood = true;
        for (int[] order : orders) {
            PriceCalculator price = () -> new BigDecimal("100.00");
            for (int item : order) {
                if (item == 0) price = new ExtraBedDecorator(price, 2);
                if (item == 1) price = new AirportPickupDecorator(price);
                if (item == 2) price = new LateCheckoutDecorator(price);
            }
            extrasGood &= price.calculate().compareTo(new BigDecimal("175.00")) == 0;
        }
        result("All six decorator orders agree", extrasGood, "Expected subtotal=175.00");

        HotelHubEnvironment boundary = env("2027-03-01");
        Booking boundaryBooking = book(boundary, 101, "2027-03-08", "2027-03-11");
        boundary.bookings().pay(boundaryBooking.id());
        boundary.paymentConfiguration().switchTo(boundary.globalPay());
        String boundaryRefund = boundary.bookings().cancel(boundaryBooking.id()).toString();
        result("Seven-day refund and original provider", boundaryRefund.equals("174.00"),
                "Refund=" + boundaryRefund + "; payment provider="
                + boundaryBooking.paymentReceipt().orElseThrow().gatewayId());

        HotelHubEnvironment crossMonth = env("2027-01-31");
        book(crossMonth, 101, "2027-01-31", "2027-02-02");
        long jan = crossMonth.reports().generate(YearMonth.of(2027, 1)).bookedRoomNights();
        long feb = crossMonth.reports().generate(YearMonth.of(2027, 2)).bookedRoomNights();
        result("Occupancy splits nights across month boundaries", jan == 1 && feb == 1,
                "January=" + jan + "; February=" + feb);
        creationRedoChecks();
        housekeepingRepositoryChecks();
    }
}
