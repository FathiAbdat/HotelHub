package hotelhub.payment;

import java.util.Objects;

public record PaymentReceipt(String gatewayId, String transactionId) {
    public PaymentReceipt {
        Objects.requireNonNull(gatewayId, "gatewayId");
        Objects.requireNonNull(transactionId, "transactionId");
    }
}
