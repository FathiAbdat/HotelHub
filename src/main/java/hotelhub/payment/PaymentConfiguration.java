package hotelhub.payment;

import java.util.Objects;

public final class PaymentConfiguration {
    private PaymentGateway activeGateway;

    public PaymentConfiguration(PaymentGateway initialGateway) {
        this.activeGateway = Objects.requireNonNull(initialGateway, "initialGateway");
    }

    public PaymentGateway activeGateway() { return activeGateway; }
    public void switchTo(PaymentGateway gateway) { activeGateway = Objects.requireNonNull(gateway, "gateway"); }
}
