package hotelhub.payment;

import hotelhub.exception.PaymentException;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class PaymentGatewayRegistry {
    private final Map<String, PaymentGateway> gateways = new HashMap<>();

    public PaymentGatewayRegistry register(PaymentGateway gateway) {
        PaymentGateway value = Objects.requireNonNull(gateway, "gateway");
        gateways.put(value.id(), value);
        return this;
    }

    public PaymentGateway find(String id) {
        PaymentGateway gateway = gateways.get(id);
        if (gateway == null) {
            throw new PaymentException("Payment gateway is not configured: " + id);
        }
        return gateway;
    }
}
