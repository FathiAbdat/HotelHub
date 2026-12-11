package hotelhub.app;

import hotelhub.booking.Booking;
import hotelhub.booking.BookingBuilder;
import hotelhub.command.CancelBookingCommand;
import hotelhub.command.CheckInCommand;
import hotelhub.command.CheckOutCommand;
import hotelhub.command.CreateBookingCommand;
import hotelhub.model.DateRange;
import hotelhub.model.Email;
import hotelhub.model.Guest;
import hotelhub.model.MembershipLevel;
import hotelhub.pricing.RamadanOfferPricingPolicy;
import hotelhub.pricing.StandardPricingPolicy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;
import java.util.UUID;
import java.util.function.BiFunction;

public final class ConsoleMenu {
    private final HotelHubEnvironment env;
    private final Path roomsFile;
    private final BiFunction<Path, Clock, HotelHubEnvironment> environmentFactory;
    private final Scanner input = new Scanner(System.in);

    public ConsoleMenu(HotelHubEnvironment env, Path roomsFile,
                       BiFunction<Path, Clock, HotelHubEnvironment> environmentFactory) {
        this.env = env;
        this.roomsFile = roomsFile;
        this.environmentFactory = environmentFactory;
    }

    public void run() {
        System.out.println("HotelHub - clean Java 17 hotel management system");
        boolean running = true;
        while (running) {
            System.out.println("\nMain menu: 1 Receptionist | 2 Housekeeping | 3 Manager"
                    + " | 4 Run acceptance scenarios | 0 Exit");
            switch (read("Choice")) {
                case "1" -> receptionistMenu();
                case "2" -> housekeepingMenu();
                case "3" -> managerMenu();
                case "4" -> new AcceptanceScenarioRunner(roomsFile, environmentFactory).runAll();
                case "0" -> running = false;
                default -> System.out.println("Unknown option");
            }
        }
    }

    private void receptionistMenu() {
        boolean active = true;
        while (active) {
            System.out.println("\nReceptionist: 1 Create | 2 Pay | 3 Check in | 4 Check out"
                    + " | 5 Cancel | 6 No-show | 7 Undo | 8 Redo | 9 List | 0 Back");
            switch (read("Choice")) {
                case "1" -> safely(this::createBooking);
                case "2" -> safely(() -> env.bookings().pay(readBookingId()));
                case "3" -> safely(() -> env.commands().execute(
                        new CheckInCommand(env.bookings(), readBookingId())));
                case "4" -> safely(() -> env.commands().execute(
                        new CheckOutCommand(env.bookings(), readBookingId())));
                case "5" -> safely(() -> env.commands().execute(
                        new CancelBookingCommand(env.bookings(), readBookingId())));
                case "6" -> safely(() -> env.bookings().markNoShow(readBookingId()));
                case "7" -> safely(env.commands()::undo);
                case "8" -> safely(env.commands()::redo);
                case "9" -> env.bookings().bookings().forEach(System.out::println);
                case "0" -> active = false;
                default -> System.out.println("Unknown option");
            }
        }
    }

    private void createBooking() {
        Guest guest = new Guest(
                read("Guest name"),
                new Email(read("Email")),
                read("Phone (optional)"),
                MembershipLevel.valueOf(read("Membership REGULAR/SILVER/GOLD").toUpperCase()));
        int roomNumber = Integer.parseInt(read("Room number"));
        LocalDate checkIn = LocalDate.parse(read("Check-in YYYY-MM-DD"));
        LocalDate checkOut = LocalDate.parse(read("Check-out YYYY-MM-DD"));
        BookingBuilder builder = env.bookings().newBookingBuilder()
                .guest(guest)
                .room(env.bookings().findRoom(roomNumber))
                .dates(new DateRange(checkIn, checkOut));
        if (yes(read("Extra bed? y/N"))) builder.withExtraBed();
        if (yes(read("Airport pickup? y/N"))) builder.withAirportPickup();
        if (yes(read("Late checkout? y/N"))) builder.withLateCheckout();
        builder.specialRequests(read("Special requests (optional)"));
        CreateBookingCommand command = new CreateBookingCommand(env.bookings(), builder);
        env.commands().execute(command);
        Booking booking = command.booking();
        System.out.println("Created " + booking);
    }

    private void housekeepingMenu() {
        boolean active = true;
        while (active) {
            System.out.println("\nHousekeeping: 1 List tasks | 2 Mark room cleaned | 0 Back");
            switch (read("Choice")) {
                case "1" -> env.housekeeping().tasks().forEach(System.out::println);
                case "2" -> safely(() -> env.housekeeping().markRoomClean(
                        UUID.fromString(read("Task ID"))));
                case "0" -> active = false;
                default -> System.out.println("Unknown option");
            }
        }
    }

    private void managerMenu() {
        boolean active = true;
        while (active) {
            System.out.println("\nManager: 1 Standard pricing | 2 Ramadan offer | 3 PayFast"
                    + " | 4 GlobalPay | 5 Monthly report | 6 Rooms | 7 Audit log | 0 Back");
            switch (read("Choice")) {
                case "1" -> env.pricingPolicies().switchTo(new StandardPricingPolicy());
                case "2" -> env.pricingPolicies().switchTo(new RamadanOfferPricingPolicy());
                case "3" -> env.paymentConfiguration().switchTo(env.payFast());
                case "4" -> env.paymentConfiguration().switchTo(env.globalPay());
                case "5" -> safely(this::monthlyReport);
                case "6" -> env.bookings().rooms().forEach(System.out::println);
                case "7" -> env.auditLog().entries().forEach(System.out::println);
                case "0" -> active = false;
                default -> System.out.println("Unknown option");
            }
        }
    }

    private void monthlyReport() {
        YearMonth month = YearMonth.parse(read("Month YYYY-MM"));
        Path destination = Path.of("reports", "report-" + month + ".txt");
        env.reports().generatePrintAndExport(month, destination);
        System.out.println("Exported to " + destination.toAbsolutePath());
    }

    private UUID readBookingId() {
        return UUID.fromString(read("Booking ID"));
    }

    private String read(String prompt) {
        System.out.print(prompt + ": ");
        return input.nextLine().trim();
    }

    private boolean yes(String value) {
        return value.equalsIgnoreCase("y") || value.equalsIgnoreCase("yes");
    }

    private void safely(Runnable action) {
        try {
            action.run();
            System.out.println("Done");
        } catch (RuntimeException exception) {
            System.out.println("ERROR: " + exception.getMessage());
        }
    }
}
