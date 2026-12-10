package hotelhub.app;

import hotelhub.audit.AuditLog;
import hotelhub.command.CommandHistory;
import hotelhub.housekeeping.HousekeepingService;
import hotelhub.notification.EmailNotificationListener;
import hotelhub.notification.SmsNotificationListener;
import hotelhub.payment.GlobalPayAdapter;
import hotelhub.payment.PayFastAdapter;
import hotelhub.payment.PaymentConfiguration;
import hotelhub.pricing.PricingPolicyContext;
import hotelhub.report.ReportService;
import hotelhub.service.BookingService;

import java.util.Objects;

public record HotelHubEnvironment(
        BookingService bookings,
        HousekeepingService housekeeping,
        PricingPolicyContext pricingPolicies,
        PaymentConfiguration paymentConfiguration,
        PayFastAdapter payFast,
        GlobalPayAdapter globalPay,
        CommandHistory commands,
        AuditLog auditLog,
        EmailNotificationListener emailNotifications,
        SmsNotificationListener smsNotifications,
        ReportService reports) {
    public HotelHubEnvironment {
        Objects.requireNonNull(bookings, "bookings");
        Objects.requireNonNull(housekeeping, "housekeeping");
        Objects.requireNonNull(pricingPolicies, "pricingPolicies");
        Objects.requireNonNull(paymentConfiguration, "paymentConfiguration");
        Objects.requireNonNull(payFast, "payFast");
        Objects.requireNonNull(globalPay, "globalPay");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(auditLog, "auditLog");
        Objects.requireNonNull(emailNotifications, "emailNotifications");
        Objects.requireNonNull(smsNotifications, "smsNotifications");
        Objects.requireNonNull(reports, "reports");
    }
}
