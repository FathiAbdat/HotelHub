package hotelhub;

import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import hotelhub.app.AcceptanceScenarioRunner;
import hotelhub.app.ConsoleMenu;
import hotelhub.app.HotelHubEnvironment;
import hotelhub.audit.AuditLog;
import hotelhub.command.CommandHistory;
import hotelhub.factory.DoubleRoomCreator;
import hotelhub.factory.RoomFactoryRegistry;
import hotelhub.factory.RoomFileLoader;
import hotelhub.factory.SingleRoomCreator;
import hotelhub.factory.SuiteRoomCreator;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.notification.AuditLogListener;
import hotelhub.notification.BookingEventPublisher;
import hotelhub.notification.EmailNotificationListener;
import hotelhub.notification.HousekeepingEventListener;
import hotelhub.notification.SmsNotificationListener;
import hotelhub.payment.GlobalPayAdapter;
import hotelhub.payment.PayFastAdapter;
import hotelhub.payment.PaymentConfiguration;
import hotelhub.payment.PaymentGatewayRegistry;
import hotelhub.pricing.PricingPolicyContext;
import hotelhub.pricing.StandardPricingPolicy;
import hotelhub.pricing.StandardRefundPolicy;
import hotelhub.report.ReportService;
import hotelhub.report.TextFileReportExporter;
import hotelhub.repository.BookingRepository;
import hotelhub.repository.HousekeepingTaskRepository;
import hotelhub.repository.InMemoryHousekeepingTaskRepository;
import hotelhub.repository.InMemoryBookingRepository;
import hotelhub.repository.InMemoryRoomRepository;
import hotelhub.repository.RoomRepository;
import hotelhub.service.BookingService;

import java.nio.file.Path;
import java.time.Clock;

/** Composition root: concrete infrastructure objects are created only here. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--acceptance")) {
            Path acceptanceRooms = args.length > 1 ? Path.of(args[1]) : Path.of("rooms.txt");
            boolean passed = new AcceptanceScenarioRunner(
                    acceptanceRooms, Main::createEnvironment).runAll();
            if (!passed) System.exit(1);
            return;
        }
        Path roomsFile = args.length > 0 ? Path.of(args[0]) : Path.of("rooms.txt");
        HotelHubEnvironment environment = createEnvironment(roomsFile, Clock.systemDefaultZone());
        new ConsoleMenu(environment, roomsFile, Main::createEnvironment).run();
    }

    public static HotelHubEnvironment createEnvironment(Path roomsFile, Clock clock) {
        RoomFactoryRegistry roomFactories = new RoomFactoryRegistry()
                .register("SINGLE", new SingleRoomCreator())
                .register("DOUBLE", new DoubleRoomCreator())
                .register("SUITE", new SuiteRoomCreator());
        RoomRepository roomRepository = new InMemoryRoomRepository();
        new RoomFileLoader(roomFactories).load(roomsFile).forEach(roomRepository::save);
        BookingRepository bookingRepository = new InMemoryBookingRepository();

        PayFastAdapter payFast = new PayFastAdapter(new PayFastClient(), "demo-merchant-key");
        GlobalPayAdapter globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo-api-token");
        PaymentGatewayRegistry gatewayRegistry = new PaymentGatewayRegistry()
                .register(payFast)
                .register(globalPay);
        PaymentConfiguration paymentConfiguration = new PaymentConfiguration(payFast);
        PricingPolicyContext pricingPolicies = new PricingPolicyContext(new StandardPricingPolicy());

        AuditLog auditLog = new AuditLog(clock);
        HousekeepingTaskRepository taskRepository = new InMemoryHousekeepingTaskRepository();
        HousekeepingService housekeeping = new HousekeepingService(taskRepository, clock);
        EmailNotificationListener emailNotifications = new EmailNotificationListener();
        SmsNotificationListener smsNotifications = new SmsNotificationListener();
        BookingEventPublisher events = new BookingEventPublisher()
                .addListener(emailNotifications)
                .addListener(smsNotifications)
                .addListener(new HousekeepingEventListener(housekeeping))
                .addListener(new AuditLogListener(auditLog));

        BookingService bookings = new BookingService(
                bookingRepository, roomRepository, pricingPolicies, paymentConfiguration,
                gatewayRegistry, new StandardRefundPolicy(), events, clock);
        CommandHistory commands = new CommandHistory(auditLog);
        ReportService reports = new ReportService(
                bookingRepository, roomRepository, new TextFileReportExporter());
        return new HotelHubEnvironment(
                bookings, housekeeping, pricingPolicies, paymentConfiguration,
                payFast, globalPay, commands, auditLog,
                emailNotifications, smsNotifications, reports);
    }
}
